package br.com.organomeno.plataforma;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Dados expostos à administração da plataforma.
 * Contêm apenas cadastro e contagens: nenhum valor, conta bancária ou lançamento das famílias.
 */
public final class AdminPlataformaDTOs {
    private AdminPlataformaDTOs() {}

    public record FamiliaResumo(Long id, String nome, String plano, boolean ativo, LocalDateTime dataCriacao,
                                long usuarios, long contas, long lancamentos, LocalDateTime ultimoAcesso,
                                List<String> administradores) {}

    public record UsuarioResumo(Long id, String nome, String email, String perfil, String status, boolean ativo,
                                boolean superAdmin, LocalDateTime dataCriacao, LocalDateTime ultimoAcesso) {}

    public record AlterarStatus(Boolean ativo) {}

    public record AlterarSuperAdmin(Boolean superAdmin) {}
}
