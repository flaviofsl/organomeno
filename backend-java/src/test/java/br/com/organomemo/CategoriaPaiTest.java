package br.com.organomemo;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.Test;
import java.util.*;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
class CategoriaPaiTest {
    private String admin() {
        String email = UUID.randomUUID() + "@categorias.test";
        given().contentType(ContentType.JSON).body(Map.of("nome", "Admin", "email", email, "senha", "123456", "confirmacaoSenha", "123456", "nomeGrupoFamiliar", "Grupo categorias"))
                .post("/api/auth/register").then().statusCode(201);
        return given().contentType(ContentType.JSON).body(Map.of("email", email, "senha", "123456"))
                .post("/api/auth/login").then().statusCode(200).extract().path("token");
    }
    private RequestSpecification api(String token) { return given().auth().oauth2(token).contentType(ContentType.JSON); }
    private Map<String,Object> categoria(String nome, Long pai) {
        Map<String,Object> dto = new HashMap<>();
        dto.put("nome", nome); dto.put("idCategoriaPai", pai); dto.put("tipo", "DESPESA");
        dto.put("icone", "house"); dto.put("cor", "blue"); dto.put("ativa", true);
        return dto;
    }
    private long criar(String token, String nome, Long pai) {
        return ((Number)api(token).body(categoria(nome, pai)).post("/api/categorias/")
                .then().statusCode(201).extract().path("id")).longValue();
    }

    @Test void criaAtualizaERemoveCategoriaPaiComPersistencia() {
        String token = admin();
        long pai = criar(token, "Habitação", null);
        long outroPai = criar(token, "Despesas fixas", null);
        long filha = criar(token, "Aluguel", pai);
        api(token).get("/api/categorias/" + filha).then().statusCode(200)
                .body("idCategoriaPai", is((int)pai)).body("nomeCategoriaPai", is("Habitação"));
        var dto = categoria("Aluguel atualizado", outroPai);
        dto.put("tipo", "AMBOS"); dto.put("icone", "car"); dto.put("cor", "emerald"); dto.put("ativa", false);
        api(token).body(dto).put("/api/categorias/" + filha).then().statusCode(200);
        api(token).get("/api/categorias/" + filha).then().statusCode(200)
                .body("idCategoriaPai", is((int)outroPai)).body("nomeCategoriaPai", is("Despesas fixas"))
                .body("tipo", is("AMBOS")).body("icone", is("car")).body("cor", is("emerald")).body("ativa", is(false));
        api(token).get("/api/categorias/").then().statusCode(200).body("find { it.id == " + filha + " }.idCategoriaPai", is((int)outroPai));
        api(token).body(categoria("Aluguel", null)).put("/api/categorias/" + filha).then().statusCode(200);
        api(token).get("/api/categorias/" + filha).then().statusCode(200).body("idCategoriaPai", nullValue());
    }

    @Test void impedeAutorreferenciaECiclosEmVariosNiveis() {
        String token = admin();
        long a = criar(token, "Raiz", null);
        long b = criar(token, "Filha", a);
        long c = criar(token, "Neta", b);
        api(token).body(categoria("Raiz", a)).put("/api/categorias/" + a).then().statusCode(400);
        api(token).body(categoria("Raiz", c)).put("/api/categorias/" + a).then().statusCode(400);
        api(token).get("/api/categorias/" + a).then().statusCode(200).body("idCategoriaPai", nullValue());
    }

    @Test void validaPaiExistenteEProtegeExclusaoDeCategoriaComFilhas() {
        String token = admin();
        api(token).body(categoria("Inválida", Long.MAX_VALUE)).post("/api/categorias/").then().statusCode(400);
        long pai = criar(token, "Pai", null);
        long filha = criar(token, "Filha", pai);
        api(token).delete("/api/categorias/" + pai).then().statusCode(400);
        api(token).body(categoria("Filha", null)).put("/api/categorias/" + filha).then().statusCode(200);
        api(token).delete("/api/categorias/" + pai).then().statusCode(204);
    }
}
