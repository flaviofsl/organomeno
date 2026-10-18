package br.com.organomeno.ofx.services;

import br.com.organomeno.despesas.entity.Despesas;
import br.com.organomeno.despesas.entity.DespesasDTO;
import br.com.organomeno.despesas.entity.DespesasMapper;
import br.com.organomeno.despesas.repository.DespesasRepository;
import br.com.organomeno.movimentacao.LivroMovimentacao;
import br.com.organomeno.movimentacao.LivroMovimentacaoDTO;
import br.com.organomeno.movimentacao.LivroMovimentacaoMapper;
import br.com.organomeno.movimentacao.LivroMovimentacaoRepository;
import br.com.organomeno.ofx.entity.ArquivoOfx;
import br.com.organomeno.ofx.entity.ArquivoOfxDTO;
import br.com.organomeno.ofx.entity.DetalhesArquivoOfxDTO;
import br.com.organomeno.ofx.repository.ArquivoOfxRepository;
import br.com.organomeno.ofx.repository.ArquivoOfxTransacaoRepository;
import br.com.organomeno.receitas.entity.Receitas;
import br.com.organomeno.receitas.entity.ReceitasDTO;
import br.com.organomeno.receitas.entity.ReceitasMapper;
import br.com.organomeno.receitas.repository.ReceitasRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@ApplicationScoped
public class ArquivoOfxServiceImpl implements ArquivoOfxService {

    @Inject br.com.organomeno.seguranca.AcessoAtual acesso;
    @Inject br.com.organomeno.seguranca.EscopoDados escopo;

    @Inject
    ArquivoOfxRepository arquivoOfxRepository;

    @Inject
    ArquivoOfxTransacaoRepository arquivoOfxTransacaoRepository;

    @Inject
    LivroMovimentacaoRepository movimentacaoRepository;

    @Inject
    ReceitasRepository receitasRepository;

    @Inject
    DespesasRepository despesasRepository;

    @Inject
    ReceitasMapper receitasMapper;

    @Inject
    DespesasMapper despesasMapper;

    @Override
    public List<ArquivoOfxDTO> listarArquivosImportados() {
        return arquivoOfxRepository.list("grupoFamiliar.id", acesso.grupoId()).stream()
                .sorted((a1, a2) -> a2.getDataImportacao().compareTo(a1.getDataImportacao()))
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    public DetalhesArquivoOfxDTO buscarDetalhesArquivo(Long idArquivo) {
        ArquivoOfx arquivoOfx = escopo.buscar(ArquivoOfx.class, idArquivo);
        if (arquivoOfx == null) {
            throw new IllegalArgumentException("Arquivo OFX não encontrado com o ID: " + idArquivo);
        }

        ArquivoOfxDTO arquivoDTO = toDTO(arquivoOfx);

        // Buscar fitIds das transações do arquivo
        List<String> fitIds = arquivoOfxTransacaoRepository.findByArquivoOfxId(idArquivo)
                .stream()
                .map(t -> t.getFitId())
                .collect(Collectors.toList());

        // Buscar receitas e despesas pelos fitIds
        List<ReceitasDTO> receitasImportadas = new ArrayList<>();
        List<DespesasDTO> despesasImportadas = new ArrayList<>();

        for (String fitId : fitIds) {
            Receitas receita = receitasRepository.find("grupoFamiliar.id = ?1 and idConta = ?2 and fitId = ?3", acesso.grupoId(), Math.toIntExact(arquivoOfx.getConta().getId()), fitId).firstResult();
            if (receita != null) {
                receitasImportadas.add(receitasMapper.toDTO(receita));
            }

            Despesas despesa = despesasRepository.find("grupoFamiliar.id = ?1 and idConta = ?2 and fitId = ?3", acesso.grupoId(), Math.toIntExact(arquivoOfx.getConta().getId()), fitId).firstResult();
            if (despesa != null) {
                despesasImportadas.add(despesasMapper.toDTO(despesa));
            }
        }

        // O vínculo explícito impede misturar movimentações de arquivos diferentes.
        List<LivroMovimentacaoDTO> movimentacoes = new ArrayList<>();

        movimentacoes.addAll(movimentacaoRepository
                .list("grupoFamiliar.id = ?1 and arquivoOfx.id = ?2", acesso.grupoId(), idArquivo).stream()
                .map(LivroMovimentacaoMapper::toDTO).collect(Collectors.toList()));

        return new DetalhesArquivoOfxDTO(arquivoDTO, receitasImportadas, despesasImportadas, movimentacoes);
    }

    private ArquivoOfxDTO toDTO(ArquivoOfx arquivoOfx) {
        ArquivoOfxDTO dto = new ArquivoOfxDTO();
        dto.setId(arquivoOfx.getId());
        dto.setNomeArquivo(arquivoOfx.getNomeArquivo());
        dto.setDataImportacao(arquivoOfx.getDataImportacao());
        dto.setIdConta(arquivoOfx.getConta().getId());
        dto.setNomeConta(arquivoOfx.getConta().getNome());
        dto.setQuantidadeReceitas(arquivoOfx.getQuantidadeReceitas());
        dto.setQuantidadeDespesas(arquivoOfx.getQuantidadeDespesas());
        return dto;
    }
}

