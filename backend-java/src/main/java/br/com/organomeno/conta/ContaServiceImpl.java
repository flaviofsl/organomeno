package br.com.organomeno.conta;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@ApplicationScoped
public class ContaServiceImpl implements ContaService {

    @Inject br.com.organomeno.seguranca.AcessoAtual acesso;
    @Inject br.com.organomeno.membro.MembroFamiliaRepository membros;
    @Inject br.com.organomeno.grupofamiliar.GrupoFamiliarRepository grupos;

    @Inject
    ContaRepository contaRepository;

    @Override
    @Transactional
    public List<ContaDTO> listarContas(Boolean ativa) {
        List<Conta> contas = ativa == null
                ? contaRepository.list("grupoFamiliar is null or grupoFamiliar.id = ?1", acesso.grupoId())
                : contaRepository.list("(grupoFamiliar is null or grupoFamiliar.id = ?1) and ativa = ?2", acesso.grupoId(), ativa);

        return contas.stream()
                .map(ContaMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ContaDTO criarConta(ContaDTO contaDTO) {
        Conta conta = ContaMapper.toEntity(contaDTO);
        conta.setGrupoFamiliar(grupos.findById(acesso.grupoId()));
        if (conta.getNome() == null || conta.getNome().isBlank()) {
            throw new IllegalArgumentException("O nome da conta é obrigatório.");
        }
        if (conta.getBanco() == null || conta.getBanco().isBlank()) {
            throw new IllegalArgumentException("O banco é obrigatório.");
        }
        definirResponsavel(conta, contaDTO.getIdMembroResponsavel());
        contaRepository.persist(conta);
        contaRepository.flush();
        return ContaMapper.toDTO(conta);
    }

    @Override
    @Transactional
    public ContaDTO buscarContaPorId(Long id) {
        Conta conta = contaRepository.findById(id);
        if (conta == null) {
            throw new IllegalArgumentException("Conta não encontrada com o ID: " + id);
        }
        if (conta.getGrupoFamiliar() != null && !conta.getGrupoFamiliar().getId().equals(acesso.grupoId()))
            throw new jakarta.ws.rs.NotFoundException("Conta não encontrada.");
        return ContaMapper.toDTO(conta);
    }

    @Override
    @Transactional
    public ContaDTO atualizarConta(Long id, ContaDTO contaDTO) {
        Conta conta = contaRepository.findById(id);
        if (conta == null) {
            throw new IllegalArgumentException("Conta não encontrada com o ID: " + id);
        }
        
        if (contaDTO.getNome() == null || contaDTO.getNome().isBlank()) {
            throw new IllegalArgumentException("O nome da conta é obrigatório.");
        }
        if (contaDTO.getBanco() == null || contaDTO.getBanco().isBlank()) {
            throw new IllegalArgumentException("O banco é obrigatório.");
        }
        
        if (conta.getGrupoFamiliar() != null && !conta.getGrupoFamiliar().getId().equals(acesso.grupoId()))
            throw new jakarta.ws.rs.NotFoundException("Conta não encontrada.");
        // Atualizar os campos
        conta.setNome(contaDTO.getNome());
        conta.setBanco(contaDTO.getBanco());
        conta.setAgencia(contaDTO.getAgencia());
        conta.setNumeroConta(contaDTO.getNumeroConta());
        conta.setTipoConta(contaDTO.getTipoConta());
        conta.setAtiva(contaDTO.getAtiva() != null ? contaDTO.getAtiva() : true);
        
        if (contaDTO.getSaldoInicial() != null && !contaDTO.getSaldoInicial().isBlank()) {
            try {
                conta.setSaldoInicial(new java.math.BigDecimal(contaDTO.getSaldoInicial().replace(",", ".")));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Saldo inicial inválido. Utilize um valor numérico.");
            }
        }
        // Não alterar o saldoAtual na atualização, mantém o valor atual
        
        definirResponsavel(conta, contaDTO.getIdMembroResponsavel());
        contaRepository.persist(conta);
        contaRepository.flush();
        return ContaMapper.toDTO(conta);
    }
    private void definirResponsavel(Conta conta, Long idMembro) {
        if (idMembro == null) { conta.setMembroResponsavel(null); return; }
        var membro = membros.find("id = ?1 and grupoFamiliar.id = ?2", idMembro, acesso.grupoId())
                .firstResultOptional().orElseThrow(() -> new IllegalArgumentException("Responsável não encontrado no grupo familiar da sessão."));
        boolean mesmoResponsavel = conta.getMembroResponsavel() != null && idMembro.equals(conta.getMembroResponsavel().getId());
        if (!Boolean.TRUE.equals(membro.getAtivo()) && !mesmoResponsavel)
            throw new IllegalArgumentException("Selecione um membro ativo como responsável.");
        if (conta.getGrupoFamiliar() == null) conta.setGrupoFamiliar(grupos.findById(acesso.grupoId()));
        conta.setMembroResponsavel(membro);
    }

}

