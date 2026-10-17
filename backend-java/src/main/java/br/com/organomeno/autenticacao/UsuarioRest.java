package br.com.organomeno.autenticacao;

import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/usuarios")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class UsuarioRest {
    @Inject
    AutenticacaoService service;

    @POST
    public Response criar(CadastroUsuarioDTO dto) {
        try { return Response.status(201).entity(service.criarUsuarioInterno(dto)).build(); }
        catch (IllegalArgumentException e) {
            return Response.status(400).entity(new AutenticacaoRest.ErroDTO(e.getMessage())).build();
        }
    }

    @GET
    public java.util.List<UsuarioDTO> listar() {
        return service.listarUsuarios();
    }

    @GET
    @Path("/{id}")
    public UsuarioDTO buscar(@PathParam("id") Long id) {
        return service.buscarUsuario(id);
    }

    @PUT
    @Path("/{id}")
    public Response atualizar(@PathParam("id") Long id, CadastroUsuarioDTO dto) {
        try {
            return Response.ok(service.atualizarUsuario(id, dto)).build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new AutenticacaoRest.ErroDTO(e.getMessage())).build();
        }
    }
}
