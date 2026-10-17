package br.com.organomeno.seguranca;

import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import java.util.*;

@Path("/perfis")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class PerfilRest {
    @Inject PerfilService service;
    @GET public List<PerfilDTO> listar() { return service.listar(); }
    @GET @Path("/permissoes") public Set<String> permissoes() { return Permissoes.todas(); }
    @GET @Path("/opcoes") public List<PerfilDTO> opcoes() { return service.listar(); }
    @GET @Path("/{id}") public PerfilDTO buscar(@PathParam("id") Long id) { return service.buscar(id); }
    @POST public Response criar(PerfilDTO dto) { return Response.status(201).entity(service.salvar(null, dto)).build(); }
    @PUT @Path("/{id}") public PerfilDTO atualizar(@PathParam("id") Long id, PerfilDTO dto) { return service.salvar(id, dto); }
    @DELETE @Path("/{id}") public Response excluir(@PathParam("id") Long id) { service.excluir(id); return Response.noContent().build(); }
}
