package br.com.organomeno.ofx.services;

import br.com.organomeno.conta.Conta;
import br.com.organomeno.conta.ContaRepository;
import br.com.organomeno.despesas.entity.Despesas;
import br.com.organomeno.despesas.entity.DespesasDTO;
import br.com.organomeno.despesas.entity.DespesasMapper;
import br.com.organomeno.despesas.repository.DespesasRepository;
import br.com.organomeno.movimentacao.LivroMovimentacao;
import br.com.organomeno.movimentacao.LivroMovimentacaoRepository;
import br.com.organomeno.ofx.entity.ArquivoOfx;
import br.com.organomeno.ofx.entity.ArquivoOfxTransacao;
import br.com.organomeno.ofx.entity.PreviewOfxDTO;
import br.com.organomeno.ofx.entity.ResultadoImportacaoOfxDTO;
import br.com.organomeno.ofx.entity.TransacaoOfxPreviewDTO;
import br.com.organomeno.ofx.leitura.LeitorDeOfx;
import br.com.organomeno.ofx.repository.ArquivoOfxRepository;
import br.com.organomeno.ofx.repository.ArquivoOfxTransacaoRepository;
import br.com.organomeno.ofx.rest.MulitipleDocumentDetailsRequest;
import br.com.organomeno.receitas.entity.Receitas;
import br.com.organomeno.receitas.entity.ReceitasDTO;
import br.com.organomeno.receitas.entity.ReceitasMapper;
import br.com.organomeno.receitas.repository.ReceitasRepository;
import com.webcohesion.ofx4j.io.OFXParseException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@ApplicationScoped
public class OfxServiceImpl implements OfxService {

    @Inject
    DespesasRepository despesasRepository;
    @Inject
    ReceitasRepository receitasRepository;
    @Inject
    DespesasMapper despesasMapper;
    @Inject
    ReceitasMapper receitasMapper;
    @Inject
    ArquivoOfxRepository arquivoOfxRepository;
    @Inject
    ArquivoOfxTransacaoRepository arquivoOfxTransacaoRepository;
    @Inject
    ContaRepository contaRepository;
    @Inject
    LivroMovimentacaoRepository movimentacaoRepository;

    @Inject br.com.organomeno.seguranca.AcessoAtual acesso;
    @Inject jakarta.persistence.EntityManager em;

    @Override
    public PreviewOfxDTO previewOfx(MulitipleDocumentDetailsRequest documentDetailsRequests) throws IOException, OFXParseException {
        validarRequest(documentDetailsRequests);

        LeitorDeOfx leitorDeOfx = new LeitorDeOfx();
        LeitorDeOfx.ResultadoImportacao resultado = leitorDeOfx.importarOFX(documentDetailsRequests);

        return toPreviewDTO(documentDetailsRequests.getFileUpload().get(0).fileName(), resultado);
    }

    @Override
    @Transactional(rollbackOn = Exception.class)
    public ResultadoImportacaoOfxDTO importarOfx(MulitipleDocumentDetailsRequest documentDetailsRequests) throws IOException, OFXParseException {
        validarFormato(documentDetailsRequests);
        // First database read: serialize retries across instances without a stale snapshot.
        Conta conta = contaRepository.findById(documentDetailsRequests.getIdConta(), jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        validarConta(conta);

        LeitorDeOfx leitorDeOfx = new LeitorDeOfx();
        LeitorDeOfx.ResultadoImportacao resultado = leitorDeOfx.importarOFX(documentDetailsRequests);

        java.util.Set<String> conhecidas = arquivoOfxTransacaoRepository
                .find("arquivoOfx.conta.id", conta.getId()).stream()
                .map(t -> chave(t.getFitId())).collect(java.util.stream.Collectors.toSet());
        java.util.Map<String, String> lote = new java.util.HashMap<>();
        List<DespesasDTO> despesasParaPersistir = new ArrayList<>();
        List<ReceitasDTO> receitasParaPersistir = new ArrayList<>();
        for (DespesasDTO item : resultado.getListaDespesas()) {
            if (nova(item.getFitId(), item.getValorBruto(), item.getDataCadastro(), conhecidas, lote)) {
                item.setDataTransacao(item.getDataCadastro());
                item.setIdConta(Math.toIntExact(conta.getId()));
                item.setIdOperador(Math.toIntExact(acesso.usuarioId()));
                despesasParaPersistir.add(item);
            }
        }
        for (ReceitasDTO item : resultado.getListaReceita()) {
            if (nova(item.getFitId(), item.getValorBruto(), item.getDataCadastro(), conhecidas, lote)) {
                item.setDataTransacao(item.getDataCadastro());
                item.setIdConta(Math.toIntExact(conta.getId()));
                item.setIdOperador(Math.toIntExact(acesso.usuarioId()));
                receitasParaPersistir.add(item);
            }
        }
        int duplicadas = resultado.getListaDespesas().size() + resultado.getListaReceita().size()
                - despesasParaPersistir.size() - receitasParaPersistir.size();
        if (despesasParaPersistir.isEmpty() && receitasParaPersistir.isEmpty())
            return resposta(null, documentDetailsRequests.getFileUpload().get(0).fileName(), 0, 0, duplicadas);

        List<Despesas> despesas = despesasMapper.toListEntity(despesasParaPersistir);
        despesas.forEach(d -> d.setGrupoFamiliar(conta.getGrupoFamiliar()));
        despesasRepository.persist(despesas);

        List<Receitas> receitas = receitasMapper.toEntityList(receitasParaPersistir);
        receitas.forEach(r -> r.setGrupoFamiliar(conta.getGrupoFamiliar()));
        receitasRepository.persist(receitas);

        ArquivoOfx arquivoOfx = new ArquivoOfx();
        arquivoOfx.setNomeArquivo(documentDetailsRequests.getFileUpload().get(0).fileName());
        arquivoOfx.setDataImportacao(LocalDateTime.now());
        arquivoOfx.setConta(conta);
        arquivoOfx.setGrupoFamiliar(conta.getGrupoFamiliar());
        arquivoOfx.setUsuarioImportador(em.getReference(br.com.organomeno.autenticacao.Usuario.class, acesso.usuarioId()));
        arquivoOfx.setQuantidadeReceitas(receitasParaPersistir.size());
        arquivoOfx.setQuantidadeDespesas(despesasParaPersistir.size());
        arquivoOfxRepository.persist(arquivoOfx);
        arquivoOfxRepository.flush();

        for (ReceitasDTO receita : receitasParaPersistir) {
            ArquivoOfxTransacao transacao = new ArquivoOfxTransacao();
            transacao.setArquivoOfx(arquivoOfx);
            transacao.setContaOrigem(conta.getId());
            transacao.setFitId(receita.getFitId().trim());
            transacao.setChaveTransacao(chave(receita.getFitId()));
            transacao.setTipoTransacao("RECEITA");
            arquivoOfxTransacaoRepository.persist(transacao);
        }

        for (DespesasDTO despesa : despesasParaPersistir) {
            ArquivoOfxTransacao transacao = new ArquivoOfxTransacao();
            transacao.setArquivoOfx(arquivoOfx);
            transacao.setContaOrigem(conta.getId());
            transacao.setFitId(despesa.getFitId().trim());
            transacao.setChaveTransacao(chave(despesa.getFitId()));
            transacao.setTipoTransacao("DESPESA");
            arquivoOfxTransacaoRepository.persist(transacao);
        }

        gravarNoLivroDeMovimentacao(despesas, receitas, conta, arquivoOfx);

        arquivoOfxTransacaoRepository.flush();
        return resposta(arquivoOfx.getId(), arquivoOfx.getNomeArquivo(), receitasParaPersistir.size(), despesasParaPersistir.size(), duplicadas);
    }

    private ResultadoImportacaoOfxDTO resposta(Long id, String nome, int receitas, int despesas, int duplicadas) {
        var dto = new ResultadoImportacaoOfxDTO(id, nome, receitas, despesas,
                receitas + " receita(s) e " + despesas + " despesa(s) importadas. "
                + duplicadas + " transação(ões) repetida(s) ignorada(s).");
        dto.setQuantidadeDuplicadas(duplicadas);
        return dto;
    }

    private static String chave(String fitId) {
        if (fitId == null || fitId.isBlank() || fitId.trim().length() > 255)
            throw new IllegalArgumentException("Cada transação OFX precisa de um FITID válido para impedir duplicações.");
        try {
            return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
                    .digest(fitId.trim().getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }

    private boolean nova(String fitId, Double valor, java.util.Date data, java.util.Set<String> conhecidas,
                         java.util.Map<String, String> lote) {
        String chave = chave(fitId);
        if (valor == null || !Double.isFinite(valor) || data == null)
            throw new IllegalArgumentException("Transação OFX com valor ou data inválidos.");
        String assinatura = BigDecimal.valueOf(valor).stripTrailingZeros() + ":" + data.getTime();
        String anterior = lote.putIfAbsent(chave, assinatura);
        if (anterior != null && !anterior.equals(assinatura))
            throw new IllegalArgumentException("O arquivo contém dados divergentes para o mesmo FITID: " + fitId);
        return anterior == null && !conhecidas.contains(chave);
    }

    private void validarFormato(MulitipleDocumentDetailsRequest request) {
        if (request.getFileUpload() == null || request.getFileUpload().size() != 1)
            throw new IllegalArgumentException("Envie exatamente um arquivo OFX.");
        if (request.getIdConta() == null) throw new IllegalArgumentException("A conta é obrigatória.");
    }

    private void validarConta(Conta conta) {
        if (conta == null) throw new IllegalArgumentException("Conta não encontrada.");
        if (conta.getGrupoFamiliar() == null || !java.util.Objects.equals(conta.getGrupoFamiliar().getId(), acesso.grupoId()))
            throw new jakarta.ws.rs.ForbiddenException("Conta de outro grupo familiar.");
    }

    private Conta validarRequest(MulitipleDocumentDetailsRequest request) {
        validarFormato(request);
        Conta conta = contaRepository.findById(request.getIdConta());
        validarConta(conta);
        return conta;
    }

    private PreviewOfxDTO toPreviewDTO(String nomeArquivo, LeitorDeOfx.ResultadoImportacao resultado) {
        List<TransacaoOfxPreviewDTO> transacoes = new ArrayList<>();

        for (ReceitasDTO receita : resultado.getListaReceita()) {
            transacoes.add(new TransacaoOfxPreviewDTO(
                    receita.getFitId(),
                    receita.getDescricao(),
                    receita.getValorBruto(),
                    receita.getDataCadastro(),
                    "RECEITA",
                    receita.getIdCategoria()
            ));
        }

        for (DespesasDTO despesa : resultado.getListaDespesas()) {
            transacoes.add(new TransacaoOfxPreviewDTO(
                    despesa.getFitId(),
                    despesa.getDescricao(),
                    despesa.getValorBruto(),
                    despesa.getDataCadastro(),
                    "DESPESA",
                    despesa.getIdCategoria()
            ));
        }

        transacoes.sort(Comparator.comparing(
                TransacaoOfxPreviewDTO::getData,
                Comparator.nullsLast(Comparator.reverseOrder())
        ));

        return new PreviewOfxDTO(
                nomeArquivo,
                transacoes,
                resultado.getListaReceita().size(),
                resultado.getListaDespesas().size()
        );
    }

    private void gravarNoLivroDeMovimentacao(List<Despesas> despesas, List<Receitas> receitas, Conta conta, ArquivoOfx arquivoOfx) {
        for (Despesas despesa : despesas) {
            LivroMovimentacao movimentacao = new LivroMovimentacao();
            movimentacao.setConta(conta);
            movimentacao.setArquivoOfx(arquivoOfx);
            movimentacao.setGrupoFamiliar(conta.getGrupoFamiliar());
            movimentacao.setUsuarioCriador(em.getReference(br.com.organomeno.autenticacao.Usuario.class, acesso.usuarioId()));
            movimentacao.setDataMovimentacao(despesa.getDataCadastro());
            movimentacao.setDescricao(despesa.getDescricao());
            movimentacao.setTipoMovimentacao("SAIDA");
            movimentacao.setValor(BigDecimal.valueOf(despesa.getValorBruto()));
            movimentacaoRepository.persist(movimentacao);
        }

        for (Receitas receita : receitas) {
            LivroMovimentacao movimentacao = new LivroMovimentacao();
            movimentacao.setConta(conta);
            movimentacao.setArquivoOfx(arquivoOfx);
            movimentacao.setGrupoFamiliar(conta.getGrupoFamiliar());
            movimentacao.setUsuarioCriador(em.getReference(br.com.organomeno.autenticacao.Usuario.class, acesso.usuarioId()));
            movimentacao.setDataMovimentacao(receita.getDataCadastro());
            movimentacao.setDescricao(receita.getDescricao());
            movimentacao.setTipoMovimentacao("ENTRADA");
            movimentacao.setValor(BigDecimal.valueOf(receita.getValorBruto()));
            movimentacaoRepository.persist(movimentacao);
        }
    }
}
