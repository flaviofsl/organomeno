package br.com.organomeno.plataforma;

import br.com.organomeno.plataforma.AdminPlataformaDTOs.AlterarStatus;
import br.com.organomeno.plataforma.AdminPlataformaDTOs.AlterarSuperAdmin;
import br.com.organomeno.plataforma.AdminPlataformaDTOs.FamiliaResumo;
import br.com.organomeno.plataforma.AdminPlataformaDTOs.UsuarioResumo;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;
import java.util.Map;

/** Administração da plataforma. Acesso liberado apenas a super admins (ver RbacFilter). */
@Path("/admin")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AdminPlataformaRest {

    @Inject AdminPlataformaService service;

    @GET
    @Path("/familias")
    public List<FamiliaResumo> familias() { return service.listarFamilias(); }

    @GET
    @Path("/familias/{id}/usuarios")
    public List<UsuarioResumo> usuarios(@PathParam("id") Long id) { return service.listarUsuarios(id); }

    @PUT
    @Path("/familias/{id}/status")
    public Response statusFamilia(@PathParam("id") Long id, AlterarStatus dto) {
        service.alterarStatusFamilia(id, dto == null ? null : dto.ativo());
        return Response.noContent().build();
    }

    @PUT
    @Path("/usuarios/{id}/status")
    public UsuarioResumo statusUsuario(@PathParam("id") Long id, AlterarStatus dto) {
        return service.alterarStatusUsuario(id, dto == null ? null : dto.ativo());
    }

    @PUT
    @Path("/usuarios/{id}/super-admin")
    public UsuarioResumo superAdmin(@PathParam("id") Long id, AlterarSuperAdmin dto) {
        return service.alterarSuperAdmin(id, dto == null ? null : dto.superAdmin());
    }

    @POST
    @Path("/usuarios/{id}/recuperacao-senha")
    public Map<String, String> recuperacaoSenha(@PathParam("id") Long id) {
        service.enviarRecuperacaoSenha(id);
        return Map.of("mensagem", "E-mail de redefinição de senha enviado.");
    }
}
