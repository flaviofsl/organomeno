package br.com.organomeno.ofx.entity;

import br.com.organomeno.lancamento.Lancamento;
import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.*;

@Entity
@Table(name = "ARQUIVO_OFX_TRANSACOES", uniqueConstraints = @UniqueConstraint(name = "UK_OFX_CONTA_CHAVE", columnNames = {"ID_CONTA_ORIGEM", "CHAVE_TRANSACAO"}))
public class ArquivoOfxTransacao extends PanacheEntityBase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID_ARQUIVO_OFX_TRANSACAO")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ID_ARQUIVO_OFX", nullable = false)
    private ArquivoOfx arquivoOfx;

    // Lançamento gerado a partir desta transação OFX (conciliação)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ID_LANCAMENTO")
    private Lancamento lancamento;

    @Column(name = "FIT_ID", nullable = false)
    private String fitId;

    @Column(name = "TIPO_TRANSACAO", nullable = false)
    private String tipoTransacao; // RECEITA ou DESPESA

    // Historical rows remain nullable because previous imports may contain duplicates.
    @Column(name = "ID_CONTA_ORIGEM")
    private Long contaOrigem;
    @Column(name = "CHAVE_TRANSACAO", length = 64)
    private String chaveTransacao;
    public void setContaOrigem(Long id) { this.contaOrigem = id; }
    public void setChaveTransacao(String chave) { this.chaveTransacao = chave; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public ArquivoOfx getArquivoOfx() { return arquivoOfx; }
    public void setArquivoOfx(ArquivoOfx arquivoOfx) { this.arquivoOfx = arquivoOfx; }

    public Lancamento getLancamento() { return lancamento; }
    public void setLancamento(Lancamento lancamento) { this.lancamento = lancamento; }

    public String getFitId() { return fitId; }
    public void setFitId(String fitId) { this.fitId = fitId; }

    public String getTipoTransacao() { return tipoTransacao; }
    public void setTipoTransacao(String tipoTransacao) { this.tipoTransacao = tipoTransacao; }
}

