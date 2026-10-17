package br.com.organomeno.conta;

public class ContaDTO {

    private String nomeMembroResponsavel;
    public String getNomeMembroResponsavel() { return nomeMembroResponsavel; }
    public void setNomeMembroResponsavel(String nomeMembroResponsavel) { this.nomeMembroResponsavel = nomeMembroResponsavel; }

    private Long id;
    private Long idGrupoFamiliar;
    private Long idMembroResponsavel;
    private String nome;
    private String banco;
    private String agencia;
    private String numeroConta;
    private String tipoConta;
    private String saldoInicial;
    private String saldoAtual;
    private Boolean ativa;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getIdGrupoFamiliar() { return idGrupoFamiliar; }
    public void setIdGrupoFamiliar(Long idGrupoFamiliar) { this.idGrupoFamiliar = idGrupoFamiliar; }

    public Long getIdMembroResponsavel() { return idMembroResponsavel; }
    public void setIdMembroResponsavel(Long idMembroResponsavel) { this.idMembroResponsavel = idMembroResponsavel; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public String getBanco() { return banco; }
    public void setBanco(String banco) { this.banco = banco; }

    public String getAgencia() { return agencia; }
    public void setAgencia(String agencia) { this.agencia = agencia; }

    public String getNumeroConta() { return numeroConta; }
    public void setNumeroConta(String numeroConta) { this.numeroConta = numeroConta; }

    public String getTipoConta() { return tipoConta; }
    public void setTipoConta(String tipoConta) { this.tipoConta = tipoConta; }

    public String getSaldoInicial() { return saldoInicial; }
    public void setSaldoInicial(String saldoInicial) { this.saldoInicial = saldoInicial; }

    public String getSaldoAtual() { return saldoAtual; }
    public void setSaldoAtual(String saldoAtual) { this.saldoAtual = saldoAtual; }

    public Boolean getAtiva() { return ativa; }
    public void setAtiva(Boolean ativa) { this.ativa = ativa; }
}

