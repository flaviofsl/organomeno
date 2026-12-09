package br.com.organomemo;

import br.com.organomeno.autenticacao.Usuario;
import io.quarkus.mailer.Mail;
import io.quarkus.mailer.MockMailbox;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
class RecuperacaoSenhaTest {

    @Inject MockMailbox mailbox;
    @Inject EntityManager em;

    @BeforeEach
    void limpar() { mailbox.clear(); }

    private String cadastrar(String senha) {
        String email = "rec-" + UUID.randomUUID() + "@example.com";
        given().contentType(ContentType.JSON)
                .body(Map.of("nome", "Rec", "email", email, "senha", senha, "confirmacaoSenha", senha, "nomeGrupoFamiliar", "Grupo rec"))
                .post("/api/auth/register").then().statusCode(201);
        return email;
    }

    private int login(String email, String senha) {
        return given().contentType(ContentType.JSON).body(Map.of("email", email, "senha", senha))
                .post("/api/auth/login").then().extract().statusCode();
    }

    private String senhaHash(String email) {
        return QuarkusTransaction.requiringNew().call(() ->
                em.createQuery("select u.senhaHash from Usuario u where u.email = ?1", String.class).setParameter(1, email).getSingleResult());
    }

    @Test
    void senhaNovaEhGravadaEmBcrypt() {
        String email = cadastrar("123456");
        assertTrue(senhaHash(email).startsWith("$2"), "hash deveria ser bcrypt");
        assertEquals(200, login(email, "123456"));
        assertEquals(401, login(email, "errada"));
    }

    @Test
    void hashAntigoSha256ContinuaEntrandoEEhMigrado() throws Exception {
        String email = cadastrar("123456");
        String legado = Base64.getEncoder().encodeToString(
                MessageDigest.getInstance("SHA-256").digest("123456".getBytes(StandardCharsets.UTF_8)));
        QuarkusTransaction.requiringNew().run(() ->
                em.createQuery("update Usuario u set u.senhaHash = ?1 where u.email = ?2").setParameter(1, legado).setParameter(2, email).executeUpdate());

        assertEquals(401, login(email, "errada"));
        assertEquals(legado, senhaHash(email));
        assertEquals(200, login(email, "123456"));
        assertTrue(senhaHash(email).startsWith("$2"), "hash antigo deveria virar bcrypt após o login");
        assertEquals(200, login(email, "123456"));
    }

    @Test
    void fluxoCompletoDeRecuperacaoPorEmail() {
        String email = cadastrar("123456");

        given().contentType(ContentType.JSON).body(Map.of("email", email))
                .post("/api/auth/forgot-password").then().statusCode(200);

        List<Mail> enviados = mailbox.getMailsSentTo(email);
        assertEquals(1, enviados.size());
        Matcher m = Pattern.compile("/reset-password\\?token=([A-Za-z0-9_-]+)").matcher(enviados.get(0).getText());
        assertTrue(m.find(), "e-mail deveria conter o link de redefinição");
        String token = m.group(1);

        // O token em texto puro não fica no banco.
        Long comTokenPlano = QuarkusTransaction.requiringNew().call(() ->
                em.createQuery("select count(t) from TokenRecuperacaoSenha t where t.token = ?1", Long.class).setParameter(1, token).getSingleResult());
        assertEquals(0L, comTokenPlano);

        given().contentType(ContentType.JSON).body(Map.of("token", token, "novaSenha", "nova-senha-1"))
                .post("/api/auth/reset-password").then().statusCode(200);
        assertEquals(401, login(email, "123456"));
        assertEquals(200, login(email, "nova-senha-1"));

        // Uso único.
        given().contentType(ContentType.JSON).body(Map.of("token", token, "novaSenha", "outra-senha"))
                .post("/api/auth/reset-password").then().statusCode(400);
    }

    @Test
    void novoPedidoInvalidaLinkAnteriorEEmailDesconhecidoNaoEnvia() {
        String email = cadastrar("123456");
        given().contentType(ContentType.JSON).body(Map.of("email", email)).post("/api/auth/forgot-password").then().statusCode(200);
        given().contentType(ContentType.JSON).body(Map.of("email", email)).post("/api/auth/forgot-password").then().statusCode(200);
        List<Mail> enviados = mailbox.getMailsSentTo(email);
        assertEquals(2, enviados.size());
        Matcher primeiro = Pattern.compile("token=([A-Za-z0-9_-]+)").matcher(enviados.get(0).getText());
        assertTrue(primeiro.find());
        given().contentType(ContentType.JSON).body(Map.of("token", primeiro.group(1), "novaSenha", "nova-senha-1"))
                .post("/api/auth/reset-password").then().statusCode(400);

        String desconhecido = "ninguem-" + UUID.randomUUID() + "@example.com";
        given().contentType(ContentType.JSON).body(Map.of("email", desconhecido)).post("/api/auth/forgot-password").then().statusCode(200);
        assertTrue(mailbox.getMailsSentTo(desconhecido) == null || mailbox.getMailsSentTo(desconhecido).isEmpty());
    }
}
