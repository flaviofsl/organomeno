package br.com.organomemo;

import br.com.organomeno.lancamento.Lancamento;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.Test;
import java.util.*;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@QuarkusTest
class LancamentoAutoriaTest {
    private record Sessao(String token, long usuario, long grupo, long perfil) {}
    private RequestSpecification api(String token) { return given().auth().oauth2(token).contentType(ContentType.JSON); }
    private Sessao login(String email) {
        var response = given().contentType(ContentType.JSON).body(Map.of("email", email, "senha", "123456"))
                .post("/api/auth/login").then().statusCode(200).extract();
        return new Sessao(response.path("token"), ((Number)response.path("usuario.id")).longValue(),
                ((Number)response.path("usuario.idGrupoFamiliar")).longValue(), ((Number)response.path("usuario.idPerfil")).longValue());
    }
    private Sessao admin() {
        String email = UUID.randomUUID() + "@lancamento.test";
        given().contentType(ContentType.JSON).body(Map.of("nome", "Admin", "email", email, "senha", "123456", "confirmacaoSenha", "123456", "nomeGrupoFamiliar", "Grupo teste lançamentos"))
                .post("/api/auth/register").then().statusCode(201);
        return login(email);
    }
    private Map<String,Object> payload(Sessao sessao) {
        Number conta = api(sessao.token).body(Map.of("nome", "Conta teste", "banco", "Banco", "ativa", true))
                .post("/api/contas/").then().statusCode(201).extract().path("id");
        Number categoria = api(sessao.token).body(Map.of("nome", "Vendas", "tipo", "RECEITA", "ativa", true))
                .post("/api/categorias/").then().statusCode(201).extract().path("id");
        Number membro = api(sessao.token).body(Map.of("nome", "Membro", "idGrupoFamiliar", sessao.grupo, "papelFinanceiro", "PROVEDOR_PRINCIPAL"))
                .post("/api/membros").then().statusCode(201).extract().path("id");
        Map<String,Object> dto = new HashMap<>();
        dto.put("idGrupoFamiliar", sessao.grupo); dto.put("idConta", conta); dto.put("idCategoria", categoria); dto.put("idMembro", membro);
        dto.put("tipo", "RECEITA"); dto.put("descricao", "venda de um relogio"); dto.put("valorBruto", 155.34); dto.put("valorLiquido", 155.34);
        dto.put("dataTransacao", "2026-10-17"); dto.put("status", "CONFIRMADO"); dto.put("recorrente", false);
        return dto;
    }
    private long criar(Sessao sessao, Map<String,Object> dto) {
        return ((Number)api(sessao.token).body(dto).post("/api/lancamentos").then().statusCode(201)
                .body("idUsuarioCriador", is((int)sessao.usuario)).body("idGrupoFamiliar", is((int)sessao.grupo)).extract().path("id")).longValue();
    }

    @Test void gravaPayloadDoFrontendSemIdUsuarioCriador() {
        Sessao sessao = admin();
        long id = criar(sessao, payload(sessao));
        QuarkusTransaction.requiringNew().run(() -> {
            Lancamento lancamento = Lancamento.findById(id);
            assertNotNull(lancamento);
            assertEquals(sessao.usuario, lancamento.getUsuarioCriador().getId());
            assertEquals(sessao.grupo, lancamento.getGrupoFamiliar().getId());
            assertEquals("venda de um relogio", lancamento.getDescricao());
        });
        api(sessao.token).get("/api/lancamentos/" + id).then().statusCode(200).body("idUsuarioCriador", is((int)sessao.usuario));
    }

    @Test void autorEGrupoSaoObtidosDaSessaoEAutoriaNaoMudaNaEdicao() {
        Sessao autor = admin();
        String editorEmail = UUID.randomUUID() + "@lancamento.test";
        api(autor.token).body(Map.of("nome", "Editor", "email", editorEmail, "senha", "123456", "confirmacaoSenha", "123456", "idPerfil", autor.perfil))
                .post("/api/usuarios").then().statusCode(201);
        Sessao editor = login(editorEmail);
        var dto = payload(autor);
        dto.remove("idGrupoFamiliar"); dto.put("idUsuarioCriador", editor.usuario);
        long id = criar(autor, dto);
        dto.put("descricao", "Descrição atualizada");
        api(editor.token).body(dto).put("/api/lancamentos/" + id).then().statusCode(200)
                .body("idUsuarioCriador", is((int)autor.usuario)).body("descricao", is("Descrição atualizada"));
    }

    @Test void recusaGrupoEMembroDeOutraSessao() {
        Sessao a = admin(); Sessao b = admin();
        var dto = payload(a); dto.put("idGrupoFamiliar", b.grupo);
        api(a.token).body(dto).post("/api/lancamentos").then().statusCode(403);
        var outro = payload(b); dto.put("idGrupoFamiliar", a.grupo); dto.put("idMembro", outro.get("idMembro"));
        api(a.token).body(dto).post("/api/lancamentos").then().statusCode(400);
        long id = criar(b, outro);
        api(a.token).get("/api/lancamentos/" + id).then().statusCode(404);
        api(a.token).queryParam("idGrupo", b.grupo).get("/api/lancamentos").then().statusCode(403);
        api(a.token).body(outro).put("/api/lancamentos/" + id).then().statusCode(404);
        api(a.token).delete("/api/lancamentos/" + id).then().statusCode(404);
    }

    @Test void referenciaInexistenteRetornaErroDeValidacao() {
        Sessao sessao = admin(); var dto = payload(sessao); dto.put("idCategoria", Long.MAX_VALUE);
        api(sessao.token).body(dto).post("/api/lancamentos").then().statusCode(400);
    }
}
