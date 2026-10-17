package br.com.organomemo;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.Test;
import java.util.*;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
class ContaResponsavelTest {
    private record Sessao(String token, long grupo) {}
    private RequestSpecification api(String token) { return given().auth().oauth2(token).contentType(ContentType.JSON); }
    private Sessao admin() {
        String email = UUID.randomUUID() + "@conta-responsavel.test";
        given().contentType(ContentType.JSON).body(Map.of("nome", "Admin", "email", email, "senha", "123456", "confirmacaoSenha", "123456", "nomeGrupoFamiliar", "Responsáveis"))
                .post("/api/auth/register").then().statusCode(201);
        return login(email);
    }
    private Sessao login(String email) {
        var response = given().contentType(ContentType.JSON).body(Map.of("email", email, "senha", "123456"))
                .post("/api/auth/login").then().statusCode(200).extract();
        return new Sessao(response.path("token"), ((Number)response.path("usuario.idGrupoFamiliar")).longValue());
    }
    private long membro(Sessao sessao, String nome) {
        return ((Number)api(sessao.token).body(Map.of("nome", nome, "idGrupoFamiliar", sessao.grupo, "papelFinanceiro", "CO_PROVEDOR"))
                .post("/api/membros").then().statusCode(201).extract().path("id")).longValue();
    }
    private Map<String,Object> conta(Long responsavel) {
        Map<String,Object> dto = new HashMap<>(); dto.put("nome", "Conta teste"); dto.put("banco", "Banco"); dto.put("ativa", true);
        dto.put("idMembroResponsavel", responsavel); return dto;
    }
    private long criar(Sessao sessao, Long responsavel) {
        return ((Number)api(sessao.token).body(conta(responsavel)).post("/api/contas/").then().statusCode(201).extract().path("id")).longValue();
    }

    @Test void responsavelOpcionalPodeSerIncluidoAlteradoERemovido() {
        Sessao s = admin(); long ana = membro(s, "Ana"), joao = membro(s, "João");
        long sem = criar(s, null);
        api(s.token).get("/api/contas/" + sem).then().statusCode(200).body("idMembroResponsavel", nullValue());
        long id = criar(s, ana);
        api(s.token).get("/api/contas/" + id).then().statusCode(200).body("idMembroResponsavel", is((int)ana)).body("nomeMembroResponsavel", is("Ana"));
        api(s.token).body(conta(joao)).put("/api/contas/" + id).then().statusCode(200);
        api(s.token).get("/api/contas/" + id).then().statusCode(200).body("idMembroResponsavel", is((int)joao));
        api(s.token).body(conta(null)).put("/api/contas/" + id).then().statusCode(200);
        api(s.token).get("/api/contas/" + id).then().statusCode(200).body("idMembroResponsavel", nullValue());
    }

    @Test void validaMembroAtivoDoGrupoEPreservaVinculoAtualInativo() {
        Sessao a = admin(), b = admin(); long outro = membro(b, "Outro grupo");
        api(a.token).body(conta(outro)).post("/api/contas/").then().statusCode(400);
        api(a.token).body(conta(Long.MAX_VALUE)).post("/api/contas/").then().statusCode(400);
        long atual = membro(a, "Atual"); long id = criar(a, atual);
        api(a.token).delete("/api/membros/" + atual).then().statusCode(204);
        api(a.token).body(conta(atual)).put("/api/contas/" + id).then().statusCode(200).body("idMembroResponsavel", is((int)atual));
        api(a.token).body(conta(atual)).post("/api/contas/").then().statusCode(400);
        api(a.token).get("/api/membros/opcoes-contas").then().statusCode(200).body("id", not(hasItem((int)atual)));
    }

    @Test void opcoesMinimasDisponiveisAoGestorDeContasSemAbrirModuloFamilia() {
        Sessao admin = admin(); long idMembro = membro(admin, "Responsável disponível");
        Number perfil = api(admin.token).body(Map.of("nome", "Gestor de contas", "ativo", true, "permissoes", List.of("contas:ler", "contas:escrever")))
                .post("/api/perfis").then().statusCode(201).extract().path("id");
        String email = UUID.randomUUID() + "@gestor.test";
        api(admin.token).body(Map.of("nome", "Gestor", "email", email, "senha", "123456", "confirmacaoSenha", "123456", "idPerfil", perfil))
                .post("/api/usuarios").then().statusCode(201);
        Sessao gestor = login(email);
        api(gestor.token).get("/api/membros/opcoes-contas").then().statusCode(200).body("id", hasItem((int)idMembro)).body("rendaMensal", everyItem(nullValue()));
        api(gestor.token).queryParam("idGrupo", gestor.grupo).get("/api/membros").then().statusCode(403);
        criar(gestor, idMembro);
    }
}
