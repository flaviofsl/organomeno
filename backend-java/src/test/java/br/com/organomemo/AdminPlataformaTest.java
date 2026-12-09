package br.com.organomemo;

import io.quarkus.mailer.MockMailbox;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
class AdminPlataformaTest {

    @Inject EntityManager em;
    @Inject MockMailbox mailbox;

    record Conta(String email, String token, long idUsuario, long idFamilia) {}

    private Conta novaFamilia(String nomeFamilia) {
        String email = "plat-" + UUID.randomUUID() + "@example.com";
        Number id = given().contentType(ContentType.JSON)
                .body(Map.of("nome", "Admin " + nomeFamilia, "email", email, "senha", "123456", "confirmacaoSenha", "123456", "nomeGrupoFamiliar", nomeFamilia))
                .post("/api/auth/register").then().statusCode(201).extract().path("id");
        var resposta = given().contentType(ContentType.JSON).body(Map.of("email", email, "senha", "123456"))
                .post("/api/auth/login").then().statusCode(200).extract();
        return new Conta(email, resposta.path("token"), id.longValue(), ((Number) resposta.path("usuario.idGrupoFamiliar")).longValue());
    }

    private Conta superAdmin() {
        Conta conta = novaFamilia("Família plataforma");
        QuarkusTransaction.requiringNew().run(() ->
                em.createQuery("update Usuario u set u.superAdmin = true where u.id = ?1").setParameter(1, conta.idUsuario()).executeUpdate());
        return conta;
    }

    private RequestSpecification api(Conta conta) {
        return given().auth().oauth2(conta.token()).contentType(ContentType.JSON);
    }

    private int login(String email) {
        return given().contentType(ContentType.JSON).body(Map.of("email", email, "senha", "123456"))
                .post("/api/auth/login").then().extract().statusCode();
    }

    @Test
    void administradorDeFamiliaNaoAcessaAreaDaPlataforma() {
        Conta admin = novaFamilia("Família comum");
        api(admin).get("/api/admin/familias").then().statusCode(403);
        api(admin).put("/api/admin/familias/" + admin.idFamilia() + "/status").then().statusCode(403);
        api(admin).get("/api/auth/me").then().statusCode(200).body("superAdmin", is(false));
        given().get("/api/admin/familias").then().statusCode(401);
    }

    @Test
    void superAdminVeTodasAsFamiliasSemDadosFinanceiros() {
        Conta plataforma = superAdmin();
        Conta outra = novaFamilia("Família listada");
        api(outra).body(Map.of("nome", "Conta corrente", "banco", "Banco X", "saldoInicial", "100.00")).post("/api/contas").then().statusCode(anyOf(is(200), is(201)));

        api(plataforma).get("/api/auth/me").then().statusCode(200).body("superAdmin", is(true));
        var familias = api(plataforma).get("/api/admin/familias").then().statusCode(200).extract().jsonPath();
        List<Map<String, Object>> lista = familias.getList("$");
        Map<String, Object> listada = lista.stream().filter(f -> ((Number) f.get("id")).longValue() == outra.idFamilia()).findFirst().orElseThrow();
        assertEquals("Família listada", listada.get("nome"));
        assertEquals(1, ((Number) listada.get("usuarios")).intValue());
        assertEquals(1, ((Number) listada.get("contas")).intValue());
        assertEquals(List.of(outra.email()), listada.get("administradores"));
        assertFalse(listada.containsKey("saldo"));

        api(plataforma).get("/api/admin/familias/" + outra.idFamilia() + "/usuarios").then().statusCode(200)
                .body("email", contains(outra.email()))
                .body("[0]", not(hasKey("senhaHash")));
        // A área da plataforma não abre os dados financeiros da outra família pelas rotas normais.
        api(plataforma).get("/api/contas").then().statusCode(200).body("nome", not(hasItem("Conta corrente")));
    }

    @Test
    void suspenderFamiliaDerrubaSessoesEImpedeLogin() {
        Conta plataforma = superAdmin();
        Conta alvo = novaFamilia("Família suspensa");

        api(plataforma).body(Map.of("ativo", false)).put("/api/admin/familias/" + alvo.idFamilia() + "/status").then().statusCode(204);
        api(alvo).get("/api/auth/me").then().statusCode(401);
        assertEquals(401, login(alvo.email()));

        api(plataforma).body(Map.of("ativo", true)).put("/api/admin/familias/" + alvo.idFamilia() + "/status").then().statusCode(204);
        assertEquals(200, login(alvo.email()));
    }

    @Test
    void naoSuspendeAPropriaFamiliaNemDesativaOProprioUsuario() {
        Conta plataforma = superAdmin();
        api(plataforma).body(Map.of("ativo", false)).put("/api/admin/familias/" + plataforma.idFamilia() + "/status")
                .then().statusCode(400).body("mensagem", containsString("própria família"));
        api(plataforma).body(Map.of("ativo", false)).put("/api/admin/usuarios/" + plataforma.idUsuario() + "/status").then().statusCode(400);
        api(plataforma).body(Map.of("superAdmin", false)).put("/api/admin/usuarios/" + plataforma.idUsuario() + "/super-admin").then().statusCode(400);
        api(plataforma).get("/api/admin/familias/999999/usuarios").then().statusCode(404);
    }

    @Test
    void desativaUsuarioEnviaRedefinicaoEPromoveOutroSuperAdmin() {
        Conta plataforma = superAdmin();
        Conta alvo = novaFamilia("Família suporte");

        api(plataforma).body(Map.of("ativo", false)).put("/api/admin/usuarios/" + alvo.idUsuario() + "/status")
                .then().statusCode(200).body("ativo", is(false)).body("status", is("INATIVO"));
        api(alvo).get("/api/auth/me").then().statusCode(401);
        assertEquals(401, login(alvo.email()));
        api(plataforma).post("/api/admin/usuarios/" + alvo.idUsuario() + "/recuperacao-senha").then().statusCode(400);

        api(plataforma).body(Map.of("ativo", true)).put("/api/admin/usuarios/" + alvo.idUsuario() + "/status").then().statusCode(200);
        assertEquals(200, login(alvo.email()));

        mailbox.clear();
        api(plataforma).post("/api/admin/usuarios/" + alvo.idUsuario() + "/recuperacao-senha").then().statusCode(200);
        assertEquals(1, mailbox.getMailsSentTo(alvo.email()).size());

        api(plataforma).body(Map.of("superAdmin", true)).put("/api/admin/usuarios/" + alvo.idUsuario() + "/super-admin")
                .then().statusCode(200).body("superAdmin", is(true));
        String novoToken = given().contentType(ContentType.JSON).body(Map.of("email", alvo.email(), "senha", "123456"))
                .post("/api/auth/login").then().statusCode(200).body("usuario.superAdmin", is(true)).extract().path("token");
        given().auth().oauth2(novoToken).get("/api/admin/familias").then().statusCode(200);
    }

    @Test
    void cadastroNaoAceitaSuperAdminEnviadoPeloCliente() {
        String email = "plat-" + UUID.randomUUID() + "@example.com";
        given().contentType(ContentType.JSON)
                .body(Map.of("nome", "Esperto", "email", email, "senha", "123456", "confirmacaoSenha", "123456",
                        "nomeGrupoFamiliar", "Família esperta", "superAdmin", true))
                .post("/api/auth/register").then().statusCode(anyOf(is(201), is(400)));
        String token = given().contentType(ContentType.JSON).body(Map.of("email", email, "senha", "123456"))
                .post("/api/auth/login").then().extract().path("token");
        if (token != null) given().auth().oauth2(token).get("/api/admin/familias").then().statusCode(403);
    }
}
