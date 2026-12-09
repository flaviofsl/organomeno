package br.com.organomeno.autenticacao;

import io.quarkus.mailer.Mail;
import io.quarkus.mailer.Mailer;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** Envia o e-mail com o link de redefinição de senha. */
@ApplicationScoped
public class EmailRecuperacaoSenha {

    private static final Logger LOG = Logger.getLogger(EmailRecuperacaoSenha.class);

    @Inject
    Mailer mailer;

    /** Endereço público do frontend, ex.: https://organomeno.com.br */
    @ConfigProperty(name = "organomeno.app-url")
    String appUrl;

    public void enviar(Usuario usuario, String token) {
        String link = appUrl.replaceAll("/+$", "") + "/reset-password?token="
                + URLEncoder.encode(token, StandardCharsets.UTF_8);
        String nome = escapar(usuario.getNome());
        String html = """
                <p>Olá, %s.</p>
                <p>Recebemos um pedido para redefinir a senha da sua conta no Organomeno.</p>
                <p><a href="%s">Clique aqui para criar uma nova senha</a>. O link vale por 2 horas e só pode ser usado uma vez.</p>
                <p>Se você não fez esse pedido, ignore este e-mail: sua senha continua a mesma.</p>
                """.formatted(nome, link);
        String texto = """
                Olá, %s.

                Recebemos um pedido para redefinir a senha da sua conta no Organomeno.
                Abra o link abaixo para criar uma nova senha (vale por 2 horas, uso único):
                %s

                Se você não fez esse pedido, ignore este e-mail.
                """.formatted(usuario.getNome(), link);
        try {
            mailer.send(Mail.withHtml(usuario.getEmail(), "Organomeno - redefinição de senha", html).setText(texto));
        } catch (RuntimeException e) {
            // A resposta da API é sempre a mesma; a falha fica só no log do servidor.
            LOG.errorf(e, "Falha ao enviar e-mail de recuperação de senha para o usuário %d", usuario.getId());
        }
    }

    private static String escapar(String valor) {
        if (valor == null) return "";
        return valor.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
