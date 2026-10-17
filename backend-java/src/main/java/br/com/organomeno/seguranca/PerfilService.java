package br.com.organomeno.seguranca;

import br.com.organomeno.grupofamiliar.GrupoFamiliar;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import java.util.*;

@ApplicationScoped
public class PerfilService {
    @Inject AcessoAtual acesso;
    @Inject EntityManager em;

    @Transactional
    public Perfil padrao(GrupoFamiliar grupo, String papel) {
        String nome = switch (papel == null ? "" : papel) {
            case "ADMIN" -> "Administrador";
            case "MEMBRO" -> "Membro";
            case "VISUALIZADOR" -> "Visualizador";
            default -> throw new ForbiddenException("Papel legado desconhecido.");
        };
        // Serializa a inicialização para logins simultâneos do mesmo grupo.
        em.lock(grupo, LockModeType.PESSIMISTIC_WRITE);
        Perfil perfil = Perfil.find("grupoFamiliar.id = ?1 and nome = ?2", grupo.getId(), nome).firstResult();
        if (perfil == null) {
            perfil = new Perfil();
            perfil.setGrupoFamiliar(grupo);
            perfil.setNome(nome);
            perfil.setCodigoSistema(papel);
            perfil.setDescricao("Perfil padrão do sistema");
            perfil.setPermissoes(switch (papel) {
                case "ADMIN" -> Permissoes.todas();
                case "MEMBRO" -> Permissoes.membro();
                default -> Permissoes.leitura();
            });
            perfil.persist();
            em.flush();
        }
        return perfil;
    }

    @Transactional
    public List<PerfilDTO> listar() {
        List<Perfil> perfis = Perfil.list("grupoFamiliar.id = ?1 order by nome", acesso.grupoId());
        return perfis.stream().map(PerfilDTO::de).toList();
    }

    public Perfil buscarDoGrupo(Long id, Long grupoId) {
        if (id == null) throw new BadRequestException("Selecione um perfil.");
        return (Perfil) Perfil.find("id = ?1 and grupoFamiliar.id = ?2", id, grupoId)
                .firstResultOptional().orElseThrow(NotFoundException::new);
    }

    @Transactional
    public PerfilDTO buscar(Long id) { return PerfilDTO.de(buscarDoGrupo(id, acesso.grupoId())); }

    @Transactional
    public PerfilDTO salvar(Long id, PerfilDTO dto) {
        if (dto == null || dto.nome() == null || dto.nome().isBlank() || dto.nome().trim().length() > 100)
            throw new BadRequestException("Informe um nome de perfil com até 100 caracteres.");
        if (dto.descricao() != null && dto.descricao().length() > 500)
            throw new BadRequestException("Descrição deve ter até 500 caracteres.");
        if (dto.permissoes() == null || !Permissoes.todas().containsAll(dto.permissoes()))
            throw new BadRequestException("Permissões inválidas.");
        if (dto.permissoes().stream().anyMatch(p -> p.endsWith(":escrever") && !dto.permissoes().contains(p.replace(":escrever", ":ler"))))
            throw new BadRequestException("Permissão de manutenção exige permissão de consulta.");
        acesso.exigirDelegacao(dto.permissoes());
        Long grupoId = acesso.grupoId();
        GrupoFamiliar grupo = em.find(GrupoFamiliar.class, grupoId, LockModeType.PESSIMISTIC_WRITE);
        Perfil perfil = id == null ? new Perfil() : buscarDoGrupo(id, grupoId);
        if (perfil.getCodigoSistema() != null) throw new ForbiddenException("Perfis padrão não podem ser alterados.");
        acesso.exigirDelegacao(perfil.getPermissoes());
        if (Perfil.count("grupoFamiliar.id = ?1 and lower(nome) = ?2 and (?3 is null or id <> ?3)", grupoId, dto.nome().trim().toLowerCase(Locale.ROOT), id) > 0)
            throw new BadRequestException("Já existe um perfil com este nome.");
        perfil.setGrupoFamiliar(grupo);
        perfil.setNome(dto.nome().trim());
        perfil.setDescricao(dto.descricao());
        perfil.setAtivo(dto.ativo());
        perfil.setPermissoes(new TreeSet<>(dto.permissoes()));
        perfil.persist();
        em.flush();
        return PerfilDTO.de(perfil);
    }

    @Transactional
    public void excluir(Long id) {
        Perfil perfil = buscarDoGrupo(id, acesso.grupoId());
        em.lock(perfil.getGrupoFamiliar(), LockModeType.PESSIMISTIC_WRITE);
        if (perfil.getCodigoSistema() != null) throw new ForbiddenException("Perfis padrão não podem ser excluídos.");
        if (br.com.organomeno.autenticacao.Usuario.count("perfil.id", id) > 0)
            throw new BadRequestException("Perfil vinculado a usuários. Remova os vínculos antes de excluir.");
        perfil.delete();
    }
}
