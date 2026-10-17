package br.com.organomeno.seguranca;

import java.util.Set;
public record PerfilDTO(Long id, String nome, String descricao, boolean ativo, boolean protegido, Set<String> permissoes) {
    public static PerfilDTO de(Perfil p) {
        return new PerfilDTO(p.getId(), p.getNome(), p.getDescricao(), p.isAtivo(), p.getCodigoSistema() != null, Set.copyOf(p.getPermissoes()));
    }
}
