package br.com.organomemo;

import br.com.organomeno.autenticacao.Usuario;
import br.com.organomeno.seguranca.Sessao;
import br.com.organomeno.seguranca.SessaoService;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.*;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
class RbacTest {
    private record Admin(String token, long id, long grupo) {}
    private RequestSpecification api(String token) { return given().auth().oauth2(token).contentType(ContentType.JSON); }
    private String email() { return UUID.randomUUID() + "@rbac.test"; }
    private String login(String email) {
        return given().contentType(ContentType.JSON).body(Map.of("email", email, "senha", "123456"))
                .post("/api/auth/login").then().statusCode(200).extract().path("token");
    }
    private Admin admin() {
        String email = email();
        var user = given().contentType(ContentType.JSON)
                .body(Map.of("nome", "Administrador teste", "email", email, "senha", "123456", "confirmacaoSenha", "123456", "nomeGrupoFamiliar", "Grupo " + email))
                .post("/api/auth/register").then().statusCode(201).extract();
        return new Admin(login(email), ((Number)user.path("id")).longValue(), ((Number)user.path("idGrupoFamiliar")).longValue());
    }
    private long perfil(Admin admin, String nome, String... permissoes) {
        return ((Number) api(admin.token).body(Map.of("nome", nome, "descricao", "Teste", "ativo", true, "permissoes", List.of(permissoes)))
                .post("/api/perfis").then().statusCode(201).extract().path("id")).longValue();
    }
    private String usuario(Admin admin, long perfil) {
        String email = email();
        api(admin.token).body(Map.of("nome", "Usuário teste", "email", email, "senha", "123456", "confirmacaoSenha", "123456", "idPerfil", perfil))
                .post("/api/usuarios").then().statusCode(201).body("idGrupoFamiliar", is((int)admin.grupo)).body("idPerfil", is((int)perfil));
        return login(email);
    }

    @Test void exigeAutenticacaoENaoAceitaTokenForjado() {
        for (String recurso : List.of("usuarios", "perfis", "contas", "categorias", "receitas", "despesas", "lancamentos", "membros", "pessoas", "transferencias", "notas", "ofx", "movimentacoes", "grupos-familiares/1", "entidades"))
            given().get("/api/" + recurso).then().statusCode(401);
        api(Base64.getEncoder().encodeToString("1:1:administrador".getBytes())).get("/api/usuarios").then().statusCode(401);
        given().get("/api/auth/me").then().statusCode(401);
    }

    @Test void leituraNaoPodeEscreverNemAdministrarUsuarios() {
        Admin admin = admin();
        long perfil = perfil(admin, "Consulta", "contas:ler");
        String token = usuario(admin, perfil);
        api(token).get("/api/contas/").then().statusCode(200);
        api(token).body(Map.of()).post("/api/contas/").then().statusCode(403);
        api(token).get("/api/usuarios").then().statusCode(403);
        api(token).get("/api/perfis").then().statusCode(403);
        api(token).get("/api/categorias/").then().statusCode(403);
        api(token).get("/api/auth/me").then().statusCode(200).body("permissoes", contains("contas:ler"));
    }

    @Test void alteracaoDePerfilTemEfeitoNaSessaoExistente() {
        Admin admin = admin();
        long perfil = perfil(admin, "Contas", "contas:ler", "contas:escrever");
        String token = usuario(admin, perfil);
        api(token).get("/api/contas/").then().statusCode(200);
        api(admin.token).body(Map.of("nome", "Contas", "ativo", true, "permissoes", List.of("contas:ler")))
                .put("/api/perfis/" + perfil).then().statusCode(200);
        api(token).body(Map.of()).post("/api/contas/").then().statusCode(403);
        api(admin.token).body(Map.of("nome", "Contas", "ativo", false, "permissoes", List.of("contas:ler")))
                .put("/api/perfis/" + perfil).then().statusCode(200);
        api(token).get("/api/contas/").then().statusCode(401);
    }

    @Test void revogaLogoutERecusaSessaoExpiradaOuUsuarioInativo() {
        Admin admin = admin();
        api(admin.token).post("/api/auth/logout").then().statusCode(204);
        api(admin.token).get("/api/auth/me").then().statusCode(401);
        Admin expirado = admin();
        QuarkusTransaction.requiringNew().run(() -> {
            Sessao sessao = Sessao.findById(SessaoService.hash(expirado.token));
            sessao.setExpiraEm(Instant.now().minusSeconds(1));
        });
        api(expirado.token).get("/api/auth/me").then().statusCode(401);
        Admin inativo = admin();
        QuarkusTransaction.requiringNew().run(() -> { Usuario u = Usuario.findById(inativo.id); u.setAtivo(false); });
        api(inativo.token).get("/api/auth/me").then().statusCode(401);
    }

    @Test void isolaUsuariosEPerfisPorGrupo() {
        Admin a = admin(); Admin b = admin();
        long perfil = perfil(a, "Privado", "contas:ler");
        api(b.token).get("/api/perfis/" + perfil).then().statusCode(404);
        api(b.token).get("/api/usuarios/" + a.id).then().statusCode(404);
        api(b.token).get("/api/usuarios").then().statusCode(200).body("id", not(hasItem((int)a.id)));
        api(b.token).get("/api/perfis").then().statusCode(200).body("id", not(hasItem((int)perfil)));
        api(b.token).body(Map.of("nome", "Invasão", "email", email(), "senha", "123456", "confirmacaoSenha", "123456", "idPerfil", perfil))
                .post("/api/usuarios").then().statusCode(404);
    }

    @Test void validaPermissoesEProtegePerfisPadrao() {
        Admin admin = admin();
        api(admin.token).body(Map.of("nome", "Inválido", "ativo", true, "permissoes", List.of("superadmin")))
                .post("/api/perfis").then().statusCode(400);
        api(admin.token).body(Map.of("nome", "Inválido", "ativo", true, "permissoes", List.of("contas:escrever")))
                .post("/api/perfis").then().statusCode(400);
        Number perfilAdmin = api(admin.token).get("/api/auth/me").then().statusCode(200).extract().path("idPerfil");
        api(admin.token).delete("/api/perfis/" + perfilAdmin).then().statusCode(403);
        api(admin.token).body(Map.of("nome", "Administrador", "ativo", true, "permissoes", List.of())).put("/api/perfis/" + perfilAdmin).then().statusCode(403);
        long outro = perfil(admin, "Outro", "contas:ler");
        api(admin.token).body(Map.of("nome", "Admin", "email", email(), "idPerfil", outro)).put("/api/usuarios/" + admin.id).then().statusCode(400);
    }

    @Test void naoConcedePermissoesQueOperadorNaoPossui() {
        Admin admin = admin();
        long limitado = perfil(admin, "Gestor limitado", "usuarios:ler", "usuarios:escrever", "perfis:ler", "perfis:escrever");
        String token = usuario(admin, limitado);
        Number adminPerfil = api(admin.token).get("/api/auth/me").then().statusCode(200).extract().path("idPerfil");
        api(token).body(Map.of("nome", "Escalação", "ativo", true, "permissoes", List.of("contas:ler"))).post("/api/perfis").then().statusCode(403);
        api(token).body(Map.of("nome", "Escalação", "email", email(), "senha", "123456", "confirmacaoSenha", "123456", "idPerfil", adminPerfil))
                .post("/api/usuarios").then().statusCode(403);
        api(token).body(Map.of("nome", "Admin invadido", "email", email(), "senha", "123456", "confirmacaoSenha", "123456"))
                .put("/api/usuarios/" + admin.id).then().statusCode(403);
    }

    @Test void migraPapelLegadoSemElevarAcesso() {
        Admin admin = admin();
        String legadoEmail = email();
        var result = given().contentType(ContentType.JSON)
                .body(Map.of("nome", "Legado", "email", legadoEmail, "senha", "123456", "confirmacaoSenha", "123456", "nomeGrupoFamiliar", "Grupo legado"))
                .post("/api/auth/register").then().statusCode(201).extract();
        long id = ((Number)result.path("id")).longValue();
        QuarkusTransaction.requiringNew().run(() -> {
            Usuario u = Usuario.findById(id); u.setPerfil(null); u.setPapel("VISUALIZADOR");
        });
        String token = login(legadoEmail);
        api(token).get("/api/auth/me").then().statusCode(200).body("nomePerfil", is("Visualizador"));
        api(token).get("/api/contas/").then().statusCode(200);
        api(token).body(Map.of()).post("/api/contas/").then().statusCode(403);
        api(token).get("/api/usuarios").then().statusCode(403);
    }

    @Test void exclusaoExigePerfilSemVinculosEPermiteCrud() {
        Admin admin = admin();
        long id = perfil(admin, "Temporário", "contas:ler");
        api(admin.token).get("/api/perfis/" + id).then().statusCode(200).body("nome", is("Temporário"));
        api(admin.token).body(Map.of("nome", "Renomeado", "descricao", "Atualizado", "ativo", true, "permissoes", List.of("categorias:ler")))
                .put("/api/perfis/" + id).then().statusCode(200).body("nome", is("Renomeado"));
        api(admin.token).delete("/api/perfis/" + id).then().statusCode(204);
        api(admin.token).get("/api/perfis/" + id).then().statusCode(404);
        long vinculado = perfil(admin, "Vinculado", "contas:ler");
        usuario(admin, vinculado);
        api(admin.token).delete("/api/perfis/" + vinculado).then().statusCode(400);
    }
}
