package br.com.organomeno.seguranca;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.*;
import jakarta.ws.rs.ext.*;
import java.util.Map;

@Provider
public class ErroSegurancaMapper implements ExceptionMapper<WebApplicationException> {
    @Override public Response toResponse(WebApplicationException e) {
        return Response.fromResponse(e.getResponse()).type(MediaType.APPLICATION_JSON)
                .entity(Map.of("mensagem", e.getMessage() == null ? "Não foi possível concluir a operação." : e.getMessage())).build();
    }
}
