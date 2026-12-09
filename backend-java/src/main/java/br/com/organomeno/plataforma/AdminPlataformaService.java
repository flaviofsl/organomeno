package br.com.organomeno.plataforma;

import br.com.organomeno.autenticacao.AutenticacaoService;
import br.com.organomeno.autenticacao.Usuario;
import br.com.organomeno.grupofamiliar.GrupoFamiliar;
import br.com.organomeno.plataforma.AdminPlataformaDTOs.FamiliaResumo;
import br.com.organomeno.plataforma.AdminPlataformaDTOs.UsuarioResumo;
import br.com.organomeno.seguranca.AcessoAtual;
import br.com.organomeno.seguranca.SessaoService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.NotFoundException;
import org.jboss.logging.Logger;

import java.time.LocalDateTime;
import java.util.*;

@ApplicationScoped
public class AdminPlataformaService {

    private static final Logger AUDITORIA = Logger.getLogger("organomeno.auditoria.plataforma");

    @Inject EntityManager em;
    @Inject AcessoAtual acesso;
    @Inject SessaoService sessoes;
    @Inject AutenticacaoService autenticacao;

    @Transactional
    public List<FamiliaResumo> listarFamilias() {
        exigirSuperAdmin();
        Map<Long, Long> usuarios = contarPorGrupo("select u.grupoFamiliar.id, count(u) from Usuario u group by u.grupoFamiliar.id");
        Map<Long, Long> contas = contarPorGrupo("select c.grupoFamiliar.id, count(c) from Conta c group by c.grupoFamiliar.id");
        Map<Long, Long> lancamentos = contarPorGrupo("select l.grupoFamiliar.id, count(l) from Lancamento l group by l.grupoFamiliar.id");
        Map<Long, LocalDateTime> ultimoAcesso = new HashMap<>();
        for (Object[] linha : em.createQuery("select u.grupoFamiliar.id, max(u.ultimoAcesso) from Usuario u group by u.grupoFamiliar.id", Object[].class).getResultList()) {
            if (linha[1] != null) ultimoAcesso.put((Long) linha[0], (LocalDateTime) linha[1]);
        }
        Map<Long, List<String>> administradores = new HashMap<>();
        for (Object[] linha : em.createQuery(
                "select u.grupoFamiliar.id, u.email from Usuario u where u.papel = 'ADMIN' order by u.email", Object[].class).getResultList()) {
            administradores.computeIfAbsent((Long) linha[0], k -> new ArrayList<>()).add((String) linha[1]);
        }
        return em.createQuery("from GrupoFamiliar g order by g.dataCriacao desc, g.id desc", GrupoFamiliar.class).getResultList().stream()
                .map(g -> new FamiliaResumo(g.getId(), g.getNome(), g.getPlano(), Boolean.TRUE.equals(g.getAtivo()), g.getDataCriacao(),
                        usuarios.getOrDefault(g.getId(), 0L), contas.getOrDefault(g.getId(), 0L), lancamentos.getOrDefault(g.getId(), 0L),
                        ultimoAcesso.get(g.getId()), administradores.getOrDefault(g.getId(), List.of())))
                .toList();
    }

    @Transactional
    public List<UsuarioResumo> listarUsuarios(Long idFamilia) {
        exigirSuperAdmin();
        familia(idFamilia, false);
        return em.createQuery("from Usuario u left join fetch u.perfil where u.grupoFamiliar.id = ?1 order by u.nome", Usuario.class)
                .setParameter(1, idFamilia).getResultList().stream().map(AdminPlataformaService::resumo).toList();
    }

    @Transactional
    public void alterarStatusFamilia(Long idFamilia, Boolean ativo) {
        exigirSuperAdmin();
        if (ativo == null) throw new BadRequestException("Informe se a família fica ativa.");
        GrupoFamiliar grupo = familia(idFamilia, true);
        if (!ativo && idFamilia.equals(acesso.grupoId()))
            throw new BadRequestException("Você não pode suspender a sua própria família.");
        grupo.setAtivo(ativo);
        if (!ativo) {
            em.createQuery("delete from Sessao s where s.usuario.id in (select u.id from Usuario u where u.grupoFamiliar.id = ?1)")
                    .setParameter(1, idFamilia).executeUpdate();
        }
        AUDITORIA.infof("Usuário %d %s a família %d", acesso.usuarioId(), ativo ? "reativou" : "suspendeu", idFamilia);
    }

    @Transactional
    public UsuarioResumo alterarStatusUsuario(Long idUsuario, Boolean ativo) {
        exigirSuperAdmin();
        if (ativo == null) throw new BadRequestException("Informe se o usuário fica ativo.");
        Usuario usuario = usuario(idUsuario);
        if (!ativo && idUsuario.equals(acesso.usuarioId()))
            throw new BadRequestException("Você não pode desativar o seu próprio usuário.");
        usuario.setAtivo(ativo);
        usuario.setStatus(ativo ? "ATIVO" : "INATIVO");
        if (!ativo) sessoes.revogarUsuario(idUsuario);
        AUDITORIA.infof("Usuário %d %s o usuário %d", acesso.usuarioId(), ativo ? "reativou" : "desativou", idUsuario);
        return resumo(usuario);
    }

    @Transactional
    public UsuarioResumo alterarSuperAdmin(Long idUsuario, Boolean superAdmin) {
        exigirSuperAdmin();
        if (superAdmin == null) throw new BadRequestException("Informe se o usuário é administrador da plataforma.");
        if (!superAdmin && idUsuario.equals(acesso.usuarioId()))
            throw new BadRequestException("Você não pode remover o seu próprio acesso de administrador da plataforma.");
        Usuario usuario = usuario(idUsuario);
        usuario.setSuperAdmin(superAdmin);
        AUDITORIA.infof("Usuário %d %s administrador da plataforma o usuário %d", acesso.usuarioId(), superAdmin ? "tornou" : "removeu como", idUsuario);
        return resumo(usuario);
    }

    @Transactional
    public void enviarRecuperacaoSenha(Long idUsuario) {
        exigirSuperAdmin();
        Usuario usuario = usuario(idUsuario);
        if (!Boolean.TRUE.equals(usuario.getAtivo()) || !"ATIVO".equals(usuario.getStatus()))
            throw new BadRequestException("Reative o usuário antes de enviar a redefinição de senha.");
        autenticacao.solicitarRecuperacaoSenha(usuario.getEmail());
        AUDITORIA.infof("Usuário %d enviou redefinição de senha para o usuário %d", acesso.usuarioId(), idUsuario);
    }

    /** Defesa em profundidade: o RbacFilter já bloqueia /admin para quem não é super admin. */
    private void exigirSuperAdmin() {
        if (!acesso.superAdmin()) throw new ForbiddenException("Acesso restrito à administração da plataforma.");
    }

    private GrupoFamiliar familia(Long id, boolean bloquear) {
        GrupoFamiliar grupo = id == null ? null
                : bloquear ? em.find(GrupoFamiliar.class, id, LockModeType.PESSIMISTIC_WRITE) : em.find(GrupoFamiliar.class, id);
        if (grupo == null) throw new NotFoundException("Família não encontrada.");
        return grupo;
    }

    private Usuario usuario(Long id) {
        Usuario usuario = id == null ? null : em.find(Usuario.class, id);
        if (usuario == null) throw new NotFoundException("Usuário não encontrado.");
        return usuario;
    }

    private Map<Long, Long> contarPorGrupo(String jpql) {
        Map<Long, Long> resultado = new HashMap<>();
        for (Object[] linha : em.createQuery(jpql, Object[].class).getResultList()) {
            if (linha[0] != null) resultado.put((Long) linha[0], (Long) linha[1]);
        }
        return resultado;
    }

    private static UsuarioResumo resumo(Usuario u) {
        String perfil = u.getPerfil() != null ? u.getPerfil().getNome() : u.getPapel();
        return new UsuarioResumo(u.getId(), u.getNome(), u.getEmail(), perfil, u.getStatus(), Boolean.TRUE.equals(u.getAtivo()),
                Boolean.TRUE.equals(u.getSuperAdmin()), u.getDataCriacao(), u.getUltimoAcesso());
    }
}
