package br.com.organomemo;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
class OfxIdempotenciaTest {
    record Sessao(String token, long conta) {}
    Sessao sessao() {
        String email = UUID.randomUUID()+"@ofx.test";
        given().contentType(ContentType.JSON).body(Map.of("nome","OFX","email",email,"senha","123456","confirmacaoSenha","123456","nomeGrupoFamiliar","OFX"))
            .post("/api/auth/register").then().statusCode(201);
        String token = given().contentType(ContentType.JSON).body(Map.of("email",email,"senha","123456"))
            .post("/api/auth/login").then().statusCode(200).extract().path("token");
        Number conta = given().auth().oauth2(token).contentType(ContentType.JSON).body(Map.of("nome","Conta OFX","banco","Banco","ativa",true))
            .post("/api/contas/").then().statusCode(201).extract().path("id");
        return new Sessao(token, conta.longValue());
    }
    String transacao(String id, String valor, String memo) {
        return "<STMTTRN><TRNTYPE>OTHER\n<DTPOSTED>20261017120000[-3:BRT]\n<TRNAMT>"+valor+"\n<FITID>"+id+"\n<MEMO>"+memo+"\n</STMTTRN>\n";
    }
    byte[] arquivo(String... transacoes) {
        return ("OFXHEADER:100\nDATA:OFXSGML\nVERSION:102\nSECURITY:NONE\nENCODING:USASCII\nCHARSET:1252\nCOMPRESSION:NONE\nOLDFILEUID:NONE\nNEWFILEUID:NONE\n\n"
            +"<OFX><SIGNONMSGSRSV1><SONRS><STATUS><CODE>0\n<SEVERITY>INFO\n</STATUS><DTSERVER>20261017120000\n<LANGUAGE>POR\n</SONRS></SIGNONMSGSRSV1>"
            +"<BANKMSGSRSV1><STMTTRNRS><TRNUID>1\n<STATUS><CODE>0\n<SEVERITY>INFO\n</STATUS><STMTRS><CURDEF>BRL\n<BANKACCTFROM><BANKID>001\n<ACCTID>123\n<ACCTTYPE>CHECKING\n</BANKACCTFROM><BANKTRANLIST><DTSTART>20261001000000\n<DTEND>20261031000000\n"
            +String.join("",transacoes)+"</BANKTRANLIST><LEDGERBAL><BALAMT>0\n<DTASOF>20261017120000\n</LEDGERBAL></STMTRS></STMTTRNRS></BANKMSGSRSV1></OFX>").getBytes(StandardCharsets.US_ASCII);
    }
    io.restassured.response.ValidatableResponse upload(Sessao s, byte[] ofx) {
        return given().auth().oauth2(s.token).multiPart("idConta", String.valueOf(s.conta))
            .multiPart("fileUpload","fatura.ofx",ofx,"application/x-ofx").post("/api/ofx/upload").then();
    }
    void contagens(Sessao s, long despesas, long receitas, long livro) {
        QuarkusTransaction.requiringNew().run(() -> {
            assertEquals(despesas, br.com.organomeno.despesas.entity.Despesas.count("idConta",(int)s.conta));
            assertEquals(receitas, br.com.organomeno.receitas.entity.Receitas.count("idConta",(int)s.conta));
            assertEquals(livro, br.com.organomeno.movimentacao.LivroMovimentacao.count("conta.id",s.conta));
        });
    }
    @Test void preencheDataTransacaoEContaSelecionadaNasReceitasEDespesas() {
        Sessao s = sessao();
        upload(s, arquivo(transacao("DATA-D", "-10", "Despesa com data"), transacao("DATA-R", "20", "Receita com data")))
                .statusCode(200);
        QuarkusTransaction.requiringNew().run(() -> {
            br.com.organomeno.despesas.entity.Despesas despesa = br.com.organomeno.despesas.entity.Despesas.find("fitId = ?1 and idConta = ?2", "DATA-D", (int)s.conta).firstResult();
            br.com.organomeno.receitas.entity.Receitas receita = br.com.organomeno.receitas.entity.Receitas.find("fitId = ?1 and idConta = ?2", "DATA-R", (int)s.conta).firstResult();
            assertNotNull(despesa);
            assertNotNull(receita);
            assertNotNull(despesa.getDataTransacao());
            assertNotNull(receita.getDataTransacao());
            assertEquals(despesa.getDataCadastro(), despesa.getDataTransacao());
            assertEquals(receita.getDataCadastro(), receita.getDataTransacao());
            assertEquals((int)s.conta, despesa.getIdConta());
            assertEquals((int)s.conta, receita.getIdConta());
        });
    }
    @Test void reenvioSobreposicaoEContasDistintas() {
        Sessao s=sessao(); byte[] ofx=arquivo(transacao("A","-10","Despesa"),transacao("B","20","Receita"));
        upload(s,ofx).statusCode(200).body("quantidadeDespesas",is(1)).body("quantidadeReceitas",is(1));
        upload(s,ofx).statusCode(200).body("quantidadeDuplicadas",is(2)).body("quantidadeDespesas",is(0));
        upload(s,arquivo(transacao("A","-10","Despesa"),transacao("C","-10","Despesa"))).statusCode(200).body("quantidadeDespesas",is(1)).body("quantidadeDuplicadas",is(1));
        contagens(s,2,1,3);
        Sessao outra=sessao(); upload(outra,ofx).statusCode(200).body("quantidadeDespesas",is(1)); contagens(outra,1,1,2);
    }
    @Test void reconheceHistoricoAnteriorAChaveUnica() {
        Sessao s=sessao(); byte[] ofx=arquivo(transacao("LEGADO","-10","Despesa"));
        upload(s,ofx).statusCode(200);
        QuarkusTransaction.requiringNew().run(() ->
            br.com.organomeno.ofx.entity.ArquivoOfxTransacao.update("contaOrigem = null, chaveTransacao = null where arquivoOfx.conta.id = ?1", s.conta));
        upload(s,ofx).statusCode(200).body("quantidadeDuplicadas",is(1)).body("quantidadeDespesas",is(0));
        contagens(s,1,0,1);
    }
    @Test void concorrenciaNaoDuplica() {
        Sessao s=sessao(); byte[] ofx=arquivo(transacao("A","-10","Despesa"),transacao("B","20","Receita"));
        var a=CompletableFuture.runAsync(()->upload(s,ofx).statusCode(200));
        var b=CompletableFuture.runAsync(()->upload(s,ofx).statusCode(200));
        CompletableFuture.allOf(a,b).join(); contagens(s,1,1,2);
    }
    @Test void falhaNoBancoDesfazTudoEPermiteReenvio() {
        Sessao s=sessao();
        upload(s,arquivo(transacao("A","-10","Ok"),transacao("B","-20","X".repeat(400)))).statusCode(500);
        contagens(s,0,0,0);
        QuarkusTransaction.requiringNew().run(() -> {
            assertEquals(0, br.com.organomeno.ofx.entity.ArquivoOfx.count("conta.id",s.conta));
            assertEquals(0, br.com.organomeno.ofx.entity.ArquivoOfxTransacao.count("arquivoOfx.conta.id",s.conta));
        });
        upload(s,arquivo(transacao("A","-10","Ok"),transacao("B","-20","Corrigida"))).statusCode(200).body("quantidadeDespesas",is(2));
        contagens(s,2,0,2);
    }
    @Test void duplicadaNoArquivoEIdentificadorAusente() {
        Sessao s=sessao(); String t=transacao("A","-10","Despesa");
        upload(s,arquivo(t,t)).statusCode(200).body("quantidadeDespesas",is(1)).body("quantidadeDuplicadas",is(1));
        upload(s,arquivo(transacao("","-20","Sem identificador"))).statusCode(400);
        contagens(s,1,0,1);
    }

    @Test void detalhesEListagemIsolamFamiliasMesmoComFitidRepetido() {
        Sessao a = sessao(), b = sessao();
        Number arquivoA = upload(a, arquivo(transacao("COMUM", "-10", "Despesa A")))
                .statusCode(200).extract().path("arquivoId");
        Number arquivoB = upload(b, arquivo(transacao("COMUM", "-30", "Despesa B")))
                .statusCode(200).extract().path("arquivoId");
        given().auth().oauth2(b.token).get("/api/ofx/listar").then().statusCode(200)
                .body("id", not(hasItem(arquivoA.intValue()))).body("id", hasItem(arquivoB.intValue()));
        given().auth().oauth2(b.token).get("/api/ofx/" + arquivoA + "/detalhes").then().statusCode(404);
        given().auth().oauth2(a.token).get("/api/ofx/" + arquivoA + "/detalhes").then().statusCode(200)
                .body("despesas.descricao", contains("Despesa A")).body("movimentacoes", hasSize(1));
        given().auth().oauth2(b.token).get("/api/ofx/" + arquivoB + "/detalhes").then().statusCode(200)
                .body("despesas.descricao", contains("Despesa B")).body("movimentacoes", hasSize(1));
    }
}
