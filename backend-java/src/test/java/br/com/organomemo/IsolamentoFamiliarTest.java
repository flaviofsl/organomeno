package br.com.organomemo;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.Test;
import java.util.Map;
import java.util.UUID;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
class IsolamentoFamiliarTest {
    record Sessao(String token, int usuario, int grupo) {}
    RequestSpecification api(Sessao s) { return given().auth().oauth2(s.token()).contentType("application/json"); }
    Sessao familia() {
        String email = UUID.randomUUID() + "@isolamento.test";
        var cadastro = given().contentType("application/json").body(Map.of("nome", "Administrador", "email", email,
                "senha", "123456", "confirmacaoSenha", "123456", "nomeGrupoFamiliar", "Família teste"))
                .post("/api/auth/register").then().statusCode(201).extract();
        String token = given().contentType("application/json").body(Map.of("email", email, "senha", "123456"))
                .post("/api/auth/login").then().statusCode(200).extract().path("token");
        return new Sessao(token, ((Number)cadastro.path("id")).intValue(), ((Number)cadastro.path("idGrupoFamiliar")).intValue());
    }
    int criar(Sessao s, String recurso, Map<String, Object> dados) {
        return ((Number)api(s).body(dados).post("/api/" + recurso).then().statusCode(201).extract().path("id")).intValue();
    }
    int conta(Sessao s) { return criar(s, "contas", Map.of("nome", "Conta", "banco", "Banco")); }

    @Test void isolaCadastrosEImpedeRelacionamentosEntreFamilias() {
        Sessao a = familia(), b = familia();
        int categoria = criar(a, "categorias", Map.of("nome", "Categoria privada", "tipo", "DESPESA"));
        int conta = conta(a);
        api(b).get("/api/categorias").then().statusCode(200).body("id", not(hasItem(categoria)));
        api(b).get("/api/categorias/" + categoria).then().statusCode(404);
        api(b).body(Map.of("nome", "Invasão")).put("/api/categorias/" + categoria).then().statusCode(404);
        api(b).delete("/api/categorias/" + categoria).then().statusCode(404);
        api(b).body(Map.of("nome", "Filha", "idCategoriaPai", categoria)).post("/api/categorias").then().statusCode(404);
        api(b).get("/api/contas").then().statusCode(200).body("id", not(hasItem(conta)));
        api(b).get("/api/contas/" + conta).then().statusCode(404);
        api(b).get("/api/grupos-familiares").then().statusCode(200).body("id", contains(b.grupo()));
        api(b).get("/api/grupos-familiares/" + a.grupo()).then().statusCode(404);
        api(b).body(Map.of("nome", "Invasão")).put("/api/grupos-familiares/" + a.grupo()).then().statusCode(404);
    }

    @Test void isolaReceitasDespesasEFiltrosEPreservaAutoria() {
        Sessao a = familia(), b = familia();
        int contaA = conta(a), contaB = conta(b);
        for (String recurso : new String[]{"receitas", "despesas"}) {
            int id = criar(a, recurso, Map.of("descricao", "Registro familiar", "valorBruto", 50, "idConta", contaA, "idOperador", b.usuario()));
            api(a).get("/api/" + recurso + "/" + id).then().statusCode(200).body("idOperador", is(a.usuario()));
            api(b).get("/api/" + recurso + "/" + id).then().statusCode(404);
            api(b).get("/api/" + recurso).then().statusCode(200).body("id", not(hasItem(id)));
            api(b).get("/api/" + recurso + "/todos").then().statusCode(200).body("id", not(hasItem(id)));
            api(b).body(Map.of("descricao", "Invasão")).put("/api/" + recurso + "/" + id).then().statusCode(404);
            api(a).body(Map.of("id", id, "idOperador", b.usuario(), "descricao", "Editado"))
                    .put("/api/" + recurso + "/" + id).then().statusCode(200).body("idOperador", is(a.usuario()));
            api(a).body(Map.of("descricao", "Conta alheia", "idConta", contaB)).post("/api/" + recurso).then().statusCode(404);
            api(b).body(Map.of("id", id)).put("/api/" + recurso + "/vincular-nota").then().statusCode(404);
        }
    }

    @Test void isolaPessoasDependenciasETransferencias() {
        Sessao a = familia(), b = familia();
        int pessoaA = criar(a, "pessoas", Map.of("nome", "Pessoa A"));
        int pessoaB = criar(b, "pessoas", Map.of("nome", "Pessoa B"));
        api(b).get("/api/pessoas").then().statusCode(200).body("id", not(hasItem(pessoaA)));
        api(a).body(Map.of("responsavelId", pessoaA, "dependenteId", pessoaB)).post("/api/pessoas/dependencias").then().statusCode(404);
        int origem = conta(a), destino = conta(a), alheia = conta(b);
        Map<String, Object> dados = Map.of("idContaOrigem", origem, "idContaDestino", destino, "valor", 10, "dataTransferencia", "2026-10-18T10:00:00");
        int transferencia = criar(a, "transferencias", dados);
        api(b).get("/api/transferencias").then().statusCode(200).body("id", not(hasItem(transferencia)));
        api(b).get("/api/transferencias/" + transferencia).then().statusCode(404);
        api(b).body(dados).put("/api/transferencias/" + transferencia).then().statusCode(404);
        api(b).delete("/api/transferencias/" + transferencia).then().statusCode(404);
        api(a).body(Map.of("idContaOrigem", origem, "idContaDestino", alheia, "valor", 10, "dataTransferencia", "2026-10-18T10:00:00"))
                .post("/api/transferencias").then().statusCode(404);
    }

    @Test void isolaNotasEEntidadesExternas() {
        Sessao a = familia(), b = familia();
        int entidade = criar(a, "entidades", Map.of("nome", "Fornecedor A", "idGrupoFamiliar", a.grupo()));
        api(b).get("/api/entidades/" + entidade).then().statusCode(404);
        api(b).get("/api/entidades?idGrupo=" + a.grupo()).then().statusCode(404);
        api(b).body(Map.of("nome", "Invasão", "idGrupoFamiliar", a.grupo())).post("/api/entidades").then().statusCode(404);
        int[] nota = new int[1];
        io.quarkus.narayana.jta.QuarkusTransaction.requiringNew().run(() -> {
            var registro = new br.com.organomeno.notaFiscal.entity.NotaFiscal();
            registro.setGrupoFamiliar(br.com.organomeno.grupofamiliar.GrupoFamiliar.findById((long)a.grupo()));
            registro.setDescricao("Nota da família A");
            registro.persist(); nota[0] = registro.getId();
        });
        api(a).get("/api/notas").then().statusCode(200).body("id", hasItem(nota[0]));
        api(b).get("/api/notas").then().statusCode(200).body("id", not(hasItem(nota[0])));
        int despesa = criar(b, "despesas", Map.of("descricao", "Despesa B", "valorBruto", 10));
        api(b).body(Map.of("id", despesa, "notaFiscal", Map.of("id", nota[0])))
                .put("/api/despesas/vincular-nota").then().statusCode(404);
    }

    @Test void membroDaMesmaFamiliaCompartilhaDadosSemTrocarAutoria() {
        Sessao a = familia();
        String email = UUID.randomUUID() + "@membro.test";
        int perfil = criar(a, "perfis", Map.of("nome", "Leitor da família", "ativo", true,
                "permissoes", java.util.List.of("lancamentos:ler")));
        api(a).body(Map.of("nome", "Membro", "email", email, "senha", "123456", "confirmacaoSenha", "123456", "idPerfil", perfil))
                .post("/api/usuarios").then().statusCode(201);
        String token = given().contentType("application/json").body(Map.of("email", email, "senha", "123456"))
                .post("/api/auth/login").then().statusCode(200).extract().path("token");
        int receita = criar(a, "receitas", Map.of("descricao", "Compartilhada", "valorBruto", 10));
        given().auth().oauth2(token).get("/api/receitas/" + receita).then().statusCode(200).body("idOperador", is(a.usuario()));
        given().auth().oauth2(token).get("/api/auth/me").then().statusCode(200).body("id", not(is(a.usuario())));
    }
}
