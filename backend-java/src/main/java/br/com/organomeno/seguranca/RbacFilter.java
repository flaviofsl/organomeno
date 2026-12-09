package br.com.organomeno.seguranca;

import br.com.organomeno.autenticacao.Usuario;
import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.*;
import jakarta.ws.rs.core.*;
import jakarta.ws.rs.ext.Provider;
import java.util.*;

@Provider
@Priority(Priorities.AUTHENTICATION)
public class RbacFilter implements ContainerRequestFilter {
    private static final Set<String> PUBLICOS = Set.of("auth/login", "auth/register", "auth/forgot-password", "auth/reset-password");
    private static final Map<String, String> RECURSOS = Map.ofEntries(
        Map.entry("usuarios", "usuarios"), Map.entry("perfis", "perfis"), Map.entry("contas", "contas"),
        Map.entry("categorias", "categorias"), Map.entry("lancamentos", "lancamentos"), Map.entry("receitas", "lancamentos"),
        Map.entry("despesas", "lancamentos"), Map.entry("movimentacoes", "lancamentos"), Map.entry("transferencias", "transferencias"),
        Map.entry("membros", "familia"), Map.entry("grupos-familiares", "familia"), Map.entry("pessoas", "pessoas"),
        Map.entry("entidades", "pessoas"), Map.entry("notas", "importacoes"), Map.entry("ofx", "importacoes"));
    @Inject SessaoService sessoes;
    @Inject AcessoAtual acesso;

    @Override
    public void filter(ContainerRequestContext request) {
        String path = request.getUriInfo().getPath().replaceAll("^/+|/+$", "");
        if (path.startsWith("api/")) path = path.substring(4);
        String method = request.getMethod();
        if ("OPTIONS".equals(method) || ("GET".equals(method) && "hello".equals(path)) || ("POST".equals(method) && PUBLICOS.contains(path))) return;
        String header = request.getHeaderString(HttpHeaders.AUTHORIZATION);
        String token = header != null && header.startsWith("Bearer ") ? header.substring(7) : null;
        Usuario usuario = sessoes.validar(token);
        if (usuario == null) { negar(request, 401, "Sessão inválida ou expirada. Entre novamente."); return; }
        acesso.definir(usuario.getId(), usuario.getGrupoFamiliar().getId(), SessaoService.hash(token));
        acesso.definirPermissoes(usuario.getPerfil().getPermissoes());
        acesso.definirSuperAdmin(Boolean.TRUE.equals(usuario.getSuperAdmin()));
        // Área da plataforma: exige super admin; não depende dos perfis da família.
        if (path.equals("admin") || path.startsWith("admin/")) {
            if (!Boolean.TRUE.equals(usuario.getSuperAdmin())) negar(request, 403, "Acesso restrito à administração da plataforma.");
            return;
        }
        if ((Set.of("GET", "PUT").contains(method) && "auth/me".equals(path)) || ("POST".equals(method) && "auth/logout".equals(path))) return;
        String recurso = RECURSOS.get(path.split("/")[0]);
        String permissao = recurso == null ? null : recurso + (Set.of("GET", "HEAD").contains(method) ? ":ler" : ":escrever");
        Set<String> permissoes = usuario.getPerfil().getPermissoes();
        // Cadastro de usuários precisa apenas das opções de perfil, sem abrir sua manutenção.
        boolean opcoes = "GET".equals(method) && "perfis/opcoes".equals(path) && permissoes.contains("usuarios:escrever");
        boolean responsaveisConta = "GET".equals(method) && "membros/opcoes-contas".equals(path) && permissoes.contains("contas:escrever");
        if (!opcoes && !responsaveisConta && (permissao == null || !permissoes.contains(permissao))) negar(request, 403, "Seu perfil não tem permissão para esta operação.");
    }
    private void negar(ContainerRequestContext r, int status, String mensagem) {
        Response.ResponseBuilder resposta = Response.status(status).type(MediaType.APPLICATION_JSON).entity(Map.of("mensagem", mensagem));
        if (status == 401) resposta.header(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        r.abortWith(resposta.build());
    }
}
