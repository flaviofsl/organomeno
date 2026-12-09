package br.com.organomeno.seguranca;

import io.vertx.core.http.HttpServerRequest;
import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.time.Duration;
import java.util.Map;

/**
 * Limita, por IP, as tentativas nos endpoints públicos de autenticação
 * (força bruta de senha, criação de contas em massa, spam de e-mails de recuperação).
 * O IP real atrás do nginx vem de quarkus.http.proxy.* (X-Forwarded-For de proxies confiáveis).
 */
@Provider
@Priority(Priorities.AUTHENTICATION - 100)
public class LimiteAutenticacaoFilter implements ContainerRequestFilter {

    private static final Map<String, LimitadorTentativas> LIMITES = Map.of(
            "auth/login", new LimitadorTentativas(10, Duration.ofMinutes(5)),
            "auth/register", new LimitadorTentativas(5, Duration.ofHours(1)),
            "auth/forgot-password", new LimitadorTentativas(5, Duration.ofHours(1)),
            "auth/reset-password", new LimitadorTentativas(10, Duration.ofMinutes(15)));

    @ConfigProperty(name = "organomeno.rate-limit.enabled", defaultValue = "true")
    boolean habilitado;

    @Context
    HttpServerRequest httpRequest;

    @Override
    public void filter(ContainerRequestContext request) {
        if (!habilitado || !"POST".equals(request.getMethod())) return;
        String path = request.getUriInfo().getPath().replaceAll("^/+|/+$", "");
        if (path.startsWith("api/")) path = path.substring(4);
        LimitadorTentativas limitador = LIMITES.get(path);
        if (limitador == null) return;
        String ip = httpRequest.remoteAddress() == null ? "desconhecido" : httpRequest.remoteAddress().hostAddress();
        long esperar = limitador.tentar(ip);
        if (esperar > 0) {
            request.abortWith(Response.status(429)
                    .header("Retry-After", esperar)
                    .type(MediaType.APPLICATION_JSON)
                    .entity(Map.of("mensagem", "Muitas tentativas. Aguarde alguns minutos e tente novamente."))
                    .build());
        }
    }
}
