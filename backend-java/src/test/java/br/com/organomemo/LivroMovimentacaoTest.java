package br.com.organomemo;

import br.com.organomeno.movimentacao.LivroMovimentacao;
import br.com.organomeno.conta.Conta;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.Test;
import java.util.*;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
class LivroMovimentacaoTest {
    private record Sessao(String token, long id, long grupo) {}
    private RequestSpecification api(String token) { return given().auth().oauth2(token).contentType(ContentType.JSON); }
    private Sessao admin() {
        String email = UUID.randomUUID() + "@livro.test";
        given().contentType(ContentType.JSON).body(Map.of("nome", "Admin livro", "email", email, "senha", "123456", "confirmacaoSenha", "123456", "nomeGrupoFamiliar", "Grupo livro"))
                .post("/api/auth/register").then().statusCode(201);
        return login(email);
    }
    private Sessao login(String email) {
        var response = given().contentType(ContentType.JSON).body(Map.of("email", email, "senha", "123456"))
                .post("/api/auth/login").then().statusCode(200).extract();
        return new Sessao(response.path("token"), ((Number)response.path("usuario.id")).longValue(), ((Number)response.path("usuario.idGrupoFamiliar")).longValue());
    }
    private long conta(Sessao sessao) {
        return ((Number)api(sessao.token).body(Map.of("nome", "Conta do livro", "banco", "Banco"))
                .post("/api/contas/").then().statusCode(201).extract().path("id")).longValue();
    }
    private Map<String,Object> dto(long conta) {
        return Map.of("idConta", conta, "nome", "Entrada do livro", "descricao", "Registro persistido", "dataMovimentacao", "2026-10-17", "valor", "1234,56", "tipoMovimentacao", "ENTRADA");
    }
    private long criar(Sessao sessao, long conta) {
        return ((Number)api(sessao.token).body(dto(conta)).post("/api/movimentacoes/").then().statusCode(201)
                .body("idGrupoFamiliar", is((int)sessao.grupo)).body("idUsuarioCriador", is((int)sessao.id))
                .extract().path("id")).longValue();
    }

    @Test void listaDadosPersistidosComContaAutorDataEValor() {
        Sessao sessao = admin(); long conta = conta(sessao); long id = criar(sessao, conta);
        api(sessao.token).get("/api/movimentacoes/").then().statusCode(200)
                .body("find { it.id == " + id + " }.nome", is("Entrada do livro"))
                .body("find { it.id == " + id + " }.nomeConta", is("Conta do livro"))
                .body("find { it.id == " + id + " }.nomeUsuarioCriador", is("Admin livro"))
                .body("find { it.id == " + id + " }.dataMovimentacao", is("2026-10-17"))
                .body("find { it.id == " + id + " }.valor", is("1234.56"));
    }

    @Test void naoExibeMovimentacoesDeOutroGrupoOuLegadoSemGrupoExplicito() {
        Sessao a = admin(), b = admin(); long contaA = conta(a); long idOutro = criar(b, conta(b));
        long[] legado = new long[1];
        QuarkusTransaction.requiringNew().run(() -> {
            LivroMovimentacao registro = new LivroMovimentacao();
            registro.setConta(Conta.findById(contaA)); registro.setNome("Legado com conta do grupo");
            registro.setDataMovimentacao(java.sql.Date.valueOf("2026-10-16")); registro.setValor(new java.math.BigDecimal("12.34"));
            registro.setTipoMovimentacao("SAIDA"); registro.persist(); legado[0] = registro.getId();
        });
        api(a.token).get("/api/movimentacoes/").then().statusCode(200).body("id", not(hasItem((int)legado[0]))).body("id", not(hasItem((int)idOutro)));
        api(a.token).get("/api/movimentacoes/" + legado[0]).then().statusCode(404);
        // Depois da atribuição explícita na migração o registro fica disponível.
        QuarkusTransaction.requiringNew().run(() -> {
            LivroMovimentacao registro = LivroMovimentacao.findById(legado[0]);
            registro.setGrupoFamiliar(registro.getConta().getGrupoFamiliar());
        });
        api(a.token).get("/api/movimentacoes/").then().statusCode(200).body("id", hasItem((int)legado[0]));
        api(a.token).get("/api/movimentacoes/" + idOutro).then().statusCode(404);
        api(a.token).body(dto(contaA)).put("/api/movimentacoes/" + idOutro).then().statusCode(404);
    }

    @Test void perfilDeConsultaLeLivroMasNaoPodeAlterar() {
        Sessao admin = admin(); long conta = conta(admin); criar(admin, conta);
        Number perfil = api(admin.token).body(Map.of("nome", "Consulta do livro", "ativo", true, "permissoes", List.of("lancamentos:ler")))
                .post("/api/perfis").then().statusCode(201).extract().path("id");
        String email = UUID.randomUUID() + "@leitor-livro.test";
        api(admin.token).body(Map.of("nome", "Leitor", "email", email, "senha", "123456", "confirmacaoSenha", "123456", "idPerfil", perfil))
                .post("/api/usuarios").then().statusCode(201);
        Sessao leitor = login(email);
        api(leitor.token).get("/api/movimentacoes/").then().statusCode(200);
        api(leitor.token).body(dto(conta)).post("/api/movimentacoes/").then().statusCode(403);
    }
}
