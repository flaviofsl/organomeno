package br.com.organomeno.seguranca;

import jakarta.enterprise.context.RequestScoped;
import jakarta.ws.rs.NotAuthorizedException;

@RequestScoped
public class AcessoAtual {
    private java.util.Set<String> permissoes = java.util.Set.of();
    public void definirPermissoes(java.util.Set<String> permissoes) { this.permissoes = java.util.Set.copyOf(permissoes); }
    public void exigirDelegacao(java.util.Set<String> solicitadas) {
        if (!permissoes.containsAll(solicitadas)) throw new jakarta.ws.rs.ForbiddenException("Não é permitido conceder permissões que você não possui.");
    }
    private Long usuarioId;
    private Long grupoId;
    private String tokenHash;
    private boolean superAdmin;
    public void definirSuperAdmin(boolean superAdmin) { this.superAdmin = superAdmin; }
    public boolean superAdmin() { usuarioId(); return superAdmin; }
    public void definir(Long usuarioId, Long grupoId, String tokenHash) {
        this.usuarioId = usuarioId;
        this.grupoId = grupoId;
        this.tokenHash = tokenHash;
    }
    public Long usuarioId() {
        if (usuarioId == null) throw new NotAuthorizedException("Bearer");
        return usuarioId;
    }
    public Long grupoId() { usuarioId(); return grupoId; }
    public String tokenHash() { usuarioId(); return tokenHash; }
}
