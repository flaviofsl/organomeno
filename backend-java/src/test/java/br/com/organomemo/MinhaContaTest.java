package br.com.organomemo;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.Test;
import java.util.*;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
class MinhaContaTest {
    private record Conta(String token, String email, long id, long perfil) {}
    private RequestSpecification api(String token) { return given().auth().oauth2(token).contentType(ContentType.JSON); }
    private String email() { return UUID.randomUUID() + "@conta.test"; }
    private String login(String email, String senha) {
        return given().contentType(ContentType.JSON).body(Map.of("email", email, "senha", senha))
                .post("/api/auth/login").then().statusCode(200).extract().path("token");
    }
    private Conta leitor() {
        String adminEmail = email();
        given().contentType(ContentType.JSON).body(Map.of("nome", "Admin", "email", adminEmail, "senha", "123456", "confirmacaoSenha", "123456", "nomeGrupoFamiliar", "Grupo teste conta"))
                .post("/api/auth/register").then().statusCode(201);
        String admin = login(adminEmail, "123456");
        Number perfil = api(admin).get("/api/perfis").then().statusCode(200).extract().path("find { it.nome == 'Visualizador' }.id");
        String email = email();
        Number id = api(admin).body(Map.of("nome", "Leitor", "email", email, "senha", "123456", "confirmacaoSenha", "123456", "idPerfil", perfil))
                .post("/api/usuarios").then().statusCode(201).extract().path("id");
        return new Conta(login(email, "123456"), email, id.longValue(), perfil.longValue());
    }

    @Test void exigeSessaoParaAlterarConta() {
        given().contentType(ContentType.JSON).body(Map.of("nome", "Teste", "email", email()))
                .put("/api/auth/me").then().statusCode(401);
    }

    @Test void leitorAlteraSomentePropriosDadosSemMudarPerfil() {
        Conta conta = leitor();
        api(conta.token).body(Map.of("nome", "Nome real atualizado", "email", conta.email, "id", -1, "idPerfil", -1, "papel", "ADMIN", "idGrupoFamiliar", -1))
                .put("/api/auth/me").then().statusCode(200).body("nome", is("Nome real atualizado"))
                .body("id", is((int)conta.id)).body("idPerfil", is((int)conta.perfil)).body("papel", is("VISUALIZADOR"));
        api(conta.token).get("/api/auth/me").then().statusCode(200).body("nome", is("Nome real atualizado"));
        api(conta.token).get("/api/usuarios").then().statusCode(403);
    }

    @Test void emailESenhaExigemSenhaAtualCorreta() {
        Conta conta = leitor();
        api(conta.token).body(Map.of("nome", "Leitor", "email", email()))
                .put("/api/auth/me").then().statusCode(400).body("mensagem", is("Senha atual incorreta."));
        api(conta.token).body(Map.of("nome", "Leitor", "email", conta.email, "senhaAtual", "errada", "novaSenha", "654321", "confirmacaoSenha", "654321"))
                .put("/api/auth/me").then().statusCode(400);
        api(conta.token).get("/api/auth/me").then().statusCode(200).body("email", is(conta.email));
    }

    @Test void atualizaEmailComConfirmacaoESemPerderPerfil() {
        Conta conta = leitor();
        String email = email();
        api(conta.token).body(Map.of("nome", "Leitor", "email", email, "senhaAtual", "123456"))
                .put("/api/auth/me").then().statusCode(200).body("email", is(email)).body("idPerfil", is((int)conta.perfil));
        login(email, "123456");
        given().contentType(ContentType.JSON).body(Map.of("email", conta.email, "senha", "123456"))
                .post("/api/auth/login").then().statusCode(401);
    }

    @Test void trocaSenhaRevogaTodasAsSessoes() {
        Conta conta = leitor();
        String outraSessao = login(conta.email, "123456");
        api(conta.token).body(Map.of("nome", "Leitor", "email", conta.email, "senhaAtual", "123456", "novaSenha", "654321", "confirmacaoSenha", "654321"))
                .put("/api/auth/me").then().statusCode(200);
        api(conta.token).get("/api/auth/me").then().statusCode(401);
        api(outraSessao).get("/api/auth/me").then().statusCode(401);
        given().contentType(ContentType.JSON).body(Map.of("email", conta.email, "senha", "123456"))
                .post("/api/auth/login").then().statusCode(401);
        String novaSessao = login(conta.email, "654321");
        api(novaSessao).get("/api/auth/me").then().statusCode(200).body("nomePerfil", is("Visualizador"));
    }
}
