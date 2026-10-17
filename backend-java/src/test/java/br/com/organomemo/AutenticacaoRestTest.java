package br.com.organomemo;

import br.com.organomeno.autenticacao.CadastroUsuarioDTO;
import br.com.organomeno.autenticacao.LoginDTO;
import br.com.organomeno.autenticacao.Usuario;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;

import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.notNullValue;
import static org.hamcrest.CoreMatchers.containsString;

@QuarkusTest
class AutenticacaoRestTest {

    @Inject
    EntityManager entityManager;

    @Test
    void testListarEEditarUsuarioPreservandoSenha() {
        CadastroUsuarioDTO dto = new CadastroUsuarioDTO();
        dto.setNome("Usuário manutenção");
        dto.setEmail("manutencao@example.com");
        dto.setSenha("123456");
        dto.setConfirmacaoSenha("123456");
        dto.setNomeGrupoFamiliar("Família manutenção");
        Number id = given().contentType(ContentType.JSON).body(dto)
                .post("/api/auth/register").then().statusCode(201).extract().path("id");

        String token = given().contentType(ContentType.JSON)
                .body(java.util.Map.of("email", "manutencao@example.com", "senha", "123456"))
                .post("/api/auth/login").then().statusCode(200).extract().path("token");

        given().auth().oauth2(token).get("/api/usuarios").then().statusCode(200)
                .body("email", org.hamcrest.Matchers.hasItem("manutencao@example.com"))
                .body("senhaHash", org.hamcrest.Matchers.everyItem(org.hamcrest.Matchers.nullValue()));
        given().auth().oauth2(token).get("/api/usuarios/" + id).then().statusCode(200)
                .body("nome", is("Usuário manutenção"));

        dto.setNome("Nome atualizado");
        dto.setEmail("atualizado@example.com");
        dto.setSenha("");
        dto.setConfirmacaoSenha("");
        given().auth().oauth2(token).contentType(ContentType.JSON).body(dto).put("/api/usuarios/" + id)
                .then().statusCode(200).body("nome", is("Nome atualizado"));
        given().auth().oauth2(token).get("/api/usuarios/" + id).then().statusCode(200)
                .body("email", is("atualizado@example.com"));
        LoginDTO login = new LoginDTO();
        login.setEmail("atualizado@example.com");
        login.setSenha("123456");
        given().contentType(ContentType.JSON).body(login).post("/api/auth/login")
                .then().statusCode(200);
    }

    @Test
    void testCadastrarUsuario() {
        CadastroUsuarioDTO dto = new CadastroUsuarioDTO();
        dto.setNome("João Silva");
        dto.setEmail("joao.test@example.com");
        dto.setSenha("123456");
        dto.setConfirmacaoSenha("123456");
        dto.setNomeGrupoFamiliar("Família Silva");

        Number id = given()
                .contentType(ContentType.JSON)
                .body(dto)
                .when().post("/api/auth/register")
                .then()
                   .statusCode(201)
                   .body("id", notNullValue())
                   .body("nome", is("João Silva"))
                   .body("email", is("joao.test@example.com"))
                   .body("papel", is("ADMIN"))
                   .body("status", is("ATIVO"))
                   .extract().path("id");

        // A nova transação verifica os dados após o commit da requisição HTTP.
        QuarkusTransaction.requiringNew().run(() -> {
            Usuario usuario = entityManager.find(Usuario.class, id.longValue());
            assertNotNull(usuario);
            assertEquals(dto.getNome(), usuario.getNome());
            assertEquals(dto.getEmail(), usuario.getEmail());
            assertNotEquals(dto.getSenha(), usuario.getSenhaHash());
            assertEquals(dto.getNomeGrupoFamiliar(), usuario.getGrupoFamiliar().getNome());
        });
    }

    @Test
    void testLoginComSucesso() {
        CadastroUsuarioDTO dto = new CadastroUsuarioDTO();
        dto.setNome("Maria Teste");
        dto.setEmail("maria.test@example.com");
        dto.setSenha("123456");
        dto.setConfirmacaoSenha("123456");
        dto.setNomeGrupoFamiliar("Família Teste");

        given()
                .contentType(ContentType.JSON)
                .body(dto)
                .when().post("/api/auth/register")
                .then()
                   .statusCode(201);

        LoginDTO login = new LoginDTO();
        login.setEmail("maria.test@example.com");
        login.setSenha("123456");

        given()
                .contentType(ContentType.JSON)
                .body(login)
                .when().post("/api/auth/login")
                .then()
                   .statusCode(200)
                   .body("token", notNullValue())
                   .body("tipo", is("Bearer"))
                   .body("usuario.email", is("maria.test@example.com"));
    }

    @Test
    void testLoginFalhaSenhaIncorreta() {
        CadastroUsuarioDTO dto = new CadastroUsuarioDTO();
        dto.setNome("Pedro Teste");
        dto.setEmail("pedro.test@example.com");
        dto.setSenha("123456");
        dto.setConfirmacaoSenha("123456");
        dto.setNomeGrupoFamiliar("Família Pedro");

        given()
                .contentType(ContentType.JSON)
                .body(dto)
                .when().post("/api/auth/register")
                .then()
                   .statusCode(201);

        LoginDTO login = new LoginDTO();
        login.setEmail("pedro.test@example.com");
        login.setSenha("999999");

        given()
                .contentType(ContentType.JSON)
                .body(login)
                .when().post("/api/auth/login")
                .then()
                   .statusCode(401)
                   .body("mensagem", containsString("Credenciais inválidas"));
    }

    @Test
    void testCadastroFalhaEmailDuplicado() {
        CadastroUsuarioDTO dto = new CadastroUsuarioDTO();
        dto.setNome("Duplicado Teste");
        dto.setEmail("duplicado.test@example.com");
        dto.setSenha("123456");
        dto.setConfirmacaoSenha("123456");
        dto.setNomeGrupoFamiliar("Família Duplicado");

        given()
                .contentType(ContentType.JSON)
                .body(dto)
                .when().post("/api/auth/register")
                .then()
                   .statusCode(201);

        dto.setEmail(" DUPLICADO.TEST@example.com ");
        given()
                .contentType(ContentType.JSON)
                .body(dto)
                .when().post("/api/auth/register")
                .then()
                   .statusCode(400)
                   .body("mensagem", containsString("já cadastrado"));
    }

    @Test
    void testSenhaNaoConfereNoCadastro() {
        CadastroUsuarioDTO dto = new CadastroUsuarioDTO();
        dto.setNome("Senha Teste");
        dto.setEmail("senha.test@example.com");
        dto.setSenha("123456");
        dto.setConfirmacaoSenha("654321");
        dto.setNomeGrupoFamiliar("Família Senha");

        given()
                .contentType(ContentType.JSON)
                .body(dto)
                .when().post("/api/auth/register")
                .then()
                   .statusCode(400)
                   .body("mensagem", containsString("não conferem"));
    }

    @Test
    void testForgotPasswordRetornaMensagem() {
        given()
                .contentType(ContentType.JSON)
                .when().post("/api/auth/forgot-password?email=nonexistent@example.com")
                .then()
                   .statusCode(200)
                   .body("mensagem", notNullValue());
    }
}
