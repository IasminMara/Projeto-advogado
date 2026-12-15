package com.projetoadvogado.financeiro.domain;

import com.projetoadvogado.shared.audit.EntidadeBaseEscritorio;
import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "contas_bancarias")
public class ContaBancaria extends EntidadeBaseEscritorio {

    public enum Tipo { CORRENTE, POUPANCA, CAIXA_INTERNO, CARTAO }

    @Column(name = "nome", nullable = false, length = 120)
    private String nome;

    @Column(name = "banco_codigo", length = 20)
    private String bancoCodigo;

    @Column(name = "agencia", length = 20)
    private String agencia;

    @Column(name = "numero_conta", length = 40)
    private String numeroConta;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 30)
    private Tipo tipo = Tipo.CORRENTE;

    @Column(name = "saldo_inicial", nullable = false, precision = 15, scale = 2)
    private BigDecimal saldoInicial = BigDecimal.ZERO;

    @Column(name = "saldo_atual", nullable = false, precision = 15, scale = 2)
    private BigDecimal saldoAtual = BigDecimal.ZERO;

    @Column(name = "ativo", nullable = false)
    private boolean ativo = true;

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getBancoCodigo() { return bancoCodigo; }
    public void setBancoCodigo(String bancoCodigo) { this.bancoCodigo = bancoCodigo; }
    public String getAgencia() { return agencia; }
    public void setAgencia(String agencia) { this.agencia = agencia; }
    public String getNumeroConta() { return numeroConta; }
    public void setNumeroConta(String numeroConta) { this.numeroConta = numeroConta; }
    public Tipo getTipo() { return tipo; }
    public void setTipo(Tipo tipo) { this.tipo = tipo; }
    public BigDecimal getSaldoInicial() { return saldoInicial; }
    public void setSaldoInicial(BigDecimal saldoInicial) { this.saldoInicial = saldoInicial; }
    public BigDecimal getSaldoAtual() { return saldoAtual; }
    public void setSaldoAtual(BigDecimal saldoAtual) { this.saldoAtual = saldoAtual; }
    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
}
