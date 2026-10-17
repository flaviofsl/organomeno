package br.com.organomeno.lancamento;

import br.com.organomeno.autenticacao.Usuario;
import br.com.organomeno.autenticacao.UsuarioRepository;
import br.com.organomeno.categoria.Categoria;
import br.com.organomeno.categoria.CategoriaRepository;
import br.com.organomeno.conta.Conta;
import br.com.organomeno.conta.ContaRepository;
import br.com.organomeno.entidade.EntidadeExterna;
import br.com.organomeno.entidade.EntidadeExternaRepository;
import br.com.organomeno.grupofamiliar.GrupoFamiliar;
import br.com.organomeno.grupofamiliar.GrupoFamiliarRepository;
import br.com.organomeno.membro.MembroFamilia;
import br.com.organomeno.membro.MembroFamiliaRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@ApplicationScoped
public class LancamentoServiceImpl implements LancamentoService {

    @Inject br.com.organomeno.seguranca.AcessoAtual acesso;
    @Inject LancamentoRepository lancamentoRepository;
    @Inject GrupoFamiliarRepository grupoFamiliarRepository;
    @Inject UsuarioRepository usuarioRepository;
    @Inject ContaRepository contaRepository;
    @Inject CategoriaRepository categoriaRepository;
    @Inject MembroFamiliaRepository membroFamiliaRepository;
    @Inject EntidadeExternaRepository entidadeExternaRepository;

    @Override
    @Transactional
    public List<LancamentoDTO> listarPorGrupo(Long idGrupoFamiliar) {
        validarGrupo(idGrupoFamiliar);
        return lancamentoRepository.findByGrupo(idGrupoFamiliar).stream()
                .map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public List<LancamentoDTO> listarPorGrupoETipo(Long idGrupoFamiliar, String tipo) {
        validarGrupo(idGrupoFamiliar);
        return lancamentoRepository.findByGrupoETipo(idGrupoFamiliar, tipo).stream()
                .map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public List<LancamentoDTO> listarPorGrupoEPeriodo(Long idGrupoFamiliar, LocalDate inicio, LocalDate fim) {
        validarGrupo(idGrupoFamiliar);
        return lancamentoRepository.findByGrupoEPeriodo(idGrupoFamiliar, inicio, fim).stream()
                .map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public LancamentoDTO buscarPorId(Long id) {
        Lancamento l = buscarDoGrupo(id);
        return toDTO(l);
    }

    @Override
    @Transactional
    public LancamentoDTO criar(LancamentoDTO dto) {
        validar(dto);
        Lancamento lancamento = new Lancamento();
        preencherEntidade(lancamento, dto);
        lancamentoRepository.persist(lancamento);
        lancamentoRepository.flush();
        return toDTO(lancamento);
    }

    @Override
    @Transactional
    public LancamentoDTO atualizar(Long id, LancamentoDTO dto) {
        Lancamento lancamento = buscarDoGrupo(id);
        validar(dto);
        preencherEntidade(lancamento, dto);
        lancamentoRepository.persist(lancamento);
        lancamentoRepository.flush();
        return toDTO(lancamento);
    }

    @Override
    @Transactional
    public void deletar(Long id) {
        Lancamento lancamento = buscarDoGrupo(id);
        lancamento.setStatus("CANCELADO");
        lancamentoRepository.persist(lancamento);
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private void validar(LancamentoDTO dto) {
        if (dto == null) throw new IllegalArgumentException("Informe os dados do lançamento.");
        validarGrupo(dto.getIdGrupoFamiliar());
        if (dto.getTipo() == null || (!dto.getTipo().equals("RECEITA") && !dto.getTipo().equals("DESPESA")))
            throw new IllegalArgumentException("Tipo deve ser RECEITA ou DESPESA.");
        if (dto.getDescricao() == null || dto.getDescricao().isBlank())
            throw new IllegalArgumentException("Descrição é obrigatória.");
        if (dto.getValorBruto() == null || dto.getValorBruto().signum() <= 0)
            throw new IllegalArgumentException("Valor deve ser maior que zero.");
        if (dto.getDataTransacao() == null)
            throw new IllegalArgumentException("Data da transação é obrigatória.");
    }

    private void preencherEntidade(Lancamento l, LancamentoDTO dto) {
        // Identidade e grupo vêm exclusivamente da sessão validada pelo RBAC.
        // O cliente não pode escolher o autor nem substituir a autoria em uma edição.
        if (l.getGrupoFamiliar() == null) {
            GrupoFamiliar grupo = grupoFamiliarRepository.findById(acesso.grupoId());
            if (grupo == null) throw new IllegalArgumentException("Grupo familiar da sessão não encontrado.");
            l.setGrupoFamiliar(grupo);
        }
        if (l.getUsuarioCriador() == null) {
            Usuario usuario = usuarioRepository.findById(acesso.usuarioId());
            if (usuario == null) throw new IllegalArgumentException("Usuário da sessão não encontrado.");
            l.setUsuarioCriador(usuario);
        }

        if (dto.getIdConta() != null) {
            Conta conta = contaRepository.findById(dto.getIdConta());
            if (conta == null) throw new IllegalArgumentException("Conta não encontrada: " + dto.getIdConta());
            validarVinculo(conta.getGrupoFamiliar(), "Conta");
            l.setConta(conta);
        }

        if (dto.getIdCategoria() != null) {
            Categoria cat = categoriaRepository.findById(dto.getIdCategoria());
            if (cat == null) throw new IllegalArgumentException("Categoria não encontrada: " + dto.getIdCategoria());
            validarVinculo(cat.getGrupoFamiliar(), "Categoria");
            l.setCategoria(cat);
        }

        if (dto.getIdMembro() != null) {
            MembroFamilia membro = membroFamiliaRepository.findById(dto.getIdMembro());
            if (membro == null) throw new IllegalArgumentException("Membro não encontrado: " + dto.getIdMembro());
            validarVinculo(membro.getGrupoFamiliar(), "Membro");
            l.setMembro(membro);
        }

        if (dto.getIdEntidadeExterna() != null) {
            EntidadeExterna entidade = entidadeExternaRepository.findById(dto.getIdEntidadeExterna());
            if (entidade == null) throw new IllegalArgumentException("Entidade externa não encontrada: " + dto.getIdEntidadeExterna());
            validarVinculo(entidade.getGrupoFamiliar(), "Entidade externa");
            l.setEntidadeExterna(entidade);
        }

        l.setTipo(dto.getTipo());
        l.setDescricao(dto.getDescricao());
        l.setValorBruto(dto.getValorBruto());
        l.setValorLiquido(dto.getValorLiquido() != null ? dto.getValorLiquido() : dto.getValorBruto());
        l.setDataTransacao(dto.getDataTransacao());
        l.setFitId(dto.getFitId());
        l.setStatus(dto.getStatus() != null ? dto.getStatus() : "CONFIRMADO");
        l.setRecorrente(dto.getRecorrente() != null ? dto.getRecorrente() : false);
    }

    private void validarGrupo(Long grupoId) {
        if (grupoId != null && !grupoId.equals(acesso.grupoId())) {
            throw new jakarta.ws.rs.ForbiddenException("O grupo do lançamento deve ser o grupo da sessão.");
        }
    }

    private void validarVinculo(GrupoFamiliar grupo, String campo) {
        // Contas e categorias legadas podem não possuir grupo cadastrado.
        if (grupo != null && !grupo.getId().equals(acesso.grupoId())) {
            throw new IllegalArgumentException(campo + " não pertence ao grupo familiar da sessão.");
        }
    }

    private Lancamento buscarDoGrupo(Long id) {
        return lancamentoRepository.find("id = ?1 and grupoFamiliar.id = ?2", id, acesso.grupoId())
                .firstResultOptional().orElseThrow(() -> new jakarta.ws.rs.NotFoundException("Lançamento não encontrado."));
    }

    private LancamentoDTO toDTO(Lancamento l) {
        LancamentoDTO dto = new LancamentoDTO();
        dto.setId(l.getId());
        dto.setTipo(l.getTipo());
        dto.setDescricao(l.getDescricao());
        dto.setValorBruto(l.getValorBruto());
        dto.setValorLiquido(l.getValorLiquido());
        dto.setDataTransacao(l.getDataTransacao());
        dto.setDataCadastro(l.getDataCadastro());
        dto.setFitId(l.getFitId());
        dto.setStatus(l.getStatus());
        dto.setRecorrente(l.getRecorrente());
        if (l.getGrupoFamiliar() != null) dto.setIdGrupoFamiliar(l.getGrupoFamiliar().getId());
        if (l.getUsuarioCriador() != null) dto.setIdUsuarioCriador(l.getUsuarioCriador().getId());
        if (l.getConta() != null) {
            dto.setIdConta(l.getConta().getId());
            dto.setNomeConta(l.getConta().getNome());
        }
        if (l.getCategoria() != null) {
            dto.setIdCategoria(l.getCategoria().getId());
            dto.setNomeCategoria(l.getCategoria().getNome());
        }
        if (l.getMembro() != null) {
            dto.setIdMembro(l.getMembro().getId());
            dto.setNomeMembro(l.getMembro().getNome());
        }
        if (l.getEntidadeExterna() != null) {
            dto.setIdEntidadeExterna(l.getEntidadeExterna().getId());
            dto.setNomeEntidadeExterna(l.getEntidadeExterna().getNome());
        }
        if (l.getNotaFiscal() != null) {
            dto.setIdNotaFiscal((long) l.getNotaFiscal().getId().intValue());
        }
        return dto;
    }
}
