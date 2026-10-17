package br.com.organomemo;

import br.com.organomeno.membro.MembroFamilia;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.Test;
import java.util.*;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
class MembroManutencaoTest {
    private record Sessao(String token, long usuario, long grupo) {}
    private RequestSpecification api(String token) { return given().auth().oauth2(token).contentType(ContentType.JSON); }
    private Sessao admin() {
        String email = UUID.randomUUID() + "@membro.test";
        given().contentType(ContentType.JSON).body(Map.of("nome", "Admin", "email", email, "senha", "123456", "confirmacaoSenha", "123456", "nomeGrupoFamiliar", "Grupo membros"))
                .post("/api/auth/register").then().statusCode(201);
        var response = given().contentType(ContentType.JSON).body(Map.of("email", email, "senha", "123456"))
                .post("/api/auth/login").then().statusCode(200).extract();
        return new Sessao(response.path("token"), ((Number)response.path("usuario.id")).longValue(), ((Number)response.path("usuario.idGrupoFamiliar")).longValue());
    }
    private Map<String,Object> membro(Sessao sessao) {
        Map<String,Object> dto = new HashMap<>();
        dto.put("nome", "Membro original"); dto.put("idGrupoFamiliar", sessao.grupo); dto.put("idUsuario", sessao.usuario);
        dto.put("papelFinanceiro", "PROVEDOR_PRINCIPAL"); dto.put("rendaMensal", 2500); dto.put("orcamentoMensal", 750);
        dto.put("dataNascimento", "1990-01-15"); dto.put("cpf", "12345678901"); dto.put("ativo", true);
        return dto;
    }
    private long criar(Sessao sessao) {
        return ((Number)api(sessao.token).body(membro(sessao)).post("/api/membros").then().statusCode(201).extract().path("id")).longValue();
    }

    @Test void editaMembroComPersistenciaECoProvedor() {
        Sessao sessao = admin(); long id = criar(sessao);
        Map<String,Object> dto = membro(sessao); dto.put("nome", "Nome atualizado"); dto.put("papelFinanceiro", "CO_PROVEDOR"); dto.put("rendaMensal", 3000);
        api(sessao.token).body(dto).put("/api/membros/" + id).then().statusCode(200);
        api(sessao.token).get("/api/membros/" + id).then().statusCode(200).body("nome", is("Nome atualizado"))
                .body("papelFinanceiro", is("CO_PROVEDOR")).body("idUsuario", is((int)sessao.usuario)).body("cpf", is("12345678901"))
                .body("dataNascimento", is("1990-01-15")).body("rendaMensal", equalTo(3000f));
    }

    @Test void desativaSemExcluirMembroNemSeuHistoricoOuUsuario() {
        Sessao sessao = admin(); long id = criar(sessao);
        Number lancamento = api(sessao.token).body(Map.of("tipo", "RECEITA", "descricao", "Histórico do membro", "valorBruto", 100, "dataTransacao", "2026-10-17", "idMembro", id))
                .post("/api/lancamentos").then().statusCode(201).extract().path("id");
        api(sessao.token).delete("/api/membros/" + id).then().statusCode(204);
        api(sessao.token).get("/api/membros/" + id).then().statusCode(200).body("ativo", is(false));
        api(sessao.token).queryParam("idGrupo", sessao.grupo).get("/api/membros").then().statusCode(200).body("id", not(hasItem((int)id)));
        api(sessao.token).get("/api/lancamentos/" + lancamento).then().statusCode(200).body("idMembro", is((int)id)).body("status", is("CONFIRMADO"));
        api(sessao.token).get("/api/auth/me").then().statusCode(200);
        QuarkusTransaction.requiringNew().run(() -> { MembroFamilia member = MembroFamilia.findById(id); assertNotNull(member); assertFalse(member.getAtivo()); });
    }

    @Test void naoPermiteOperarMembroDeOutroGrupo() {
        Sessao a = admin(); Sessao b = admin(); long id = criar(b);
        api(a.token).get("/api/membros/" + id).then().statusCode(404);
        api(a.token).body(membro(a)).put("/api/membros/" + id).then().statusCode(404);
        api(a.token).delete("/api/membros/" + id).then().statusCode(404);
        api(a.token).queryParam("idGrupo", b.grupo).get("/api/membros").then().statusCode(403);
        api(a.token).body(membro(b)).post("/api/membros").then().statusCode(403);
    }
}
