package com.projetoadvogado.financeiro.domain;

import com.projetoadvogado.rh.domain.Funcionario;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "contas_a_pagar")
public class ContaPagar extends BaseTituloFinanceiro {

    public enum Status { PENDENTE, PAGO, PARCIAL, ATRASADO, CANCELADO }

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fornecedor_id")
    private Fornecedor fornecedor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "funcionario_id")
    private Funcionario funcionario;

    @Column(name = "juros_multa", nullable = false, precision = 15, scale = 2)
    private BigDecimal jurosMulta = BigDecimal.ZERO;

    @Column(name = "desconto", nullable = false, precision = 15, scale = 2)
    private BigDecimal desconto = BigDecimal.ZERO;

    @Column(name = "valor_pago", nullable = false, precision = 15, scale = 2)
    private BigDecimal valorPago = BigDecimal.ZERO;

    @Column(name = "data_pagamento")
    private LocalDate dataPagamento;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private Status status = Status.PENDENTE;

    public BigDecimal getValorLiquidoDevido() {
        return getValorOriginal().add(jurosMulta).subtract(desconto);
    }

    public BigDecimal getSaldoEmAberto() {
        BigDecimal saldo = getValorLiquidoDevido().subtract(valorPago);
        return saldo.compareTo(BigDecimal.ZERO) > 0 ? saldo : BigDecimal.ZERO;
    }

    public Fornecedor getFornecedor() { return fornecedor; }
    public void setFornecedor(Fornecedor fornecedor) { this.fornecedor = fornecedor; }
    public Funcionario getFuncionario() { return funcionario; }
    public void setFuncionario(Funcionario funcionario) { this.funcionario = funcionario; }
    public BigDecimal getJurosMulta() { return jurosMulta; }
    public void setJurosMulta(BigDecimal jurosMulta) { this.jurosMulta = jurosMulta; }
    public BigDecimal getDesconto() { return desconto; }
    public void setDesconto(BigDecimal desconto) { this.desconto = desconto; }
    public BigDecimal getValorPago() { return valorPago; }
    public void setValorPago(BigDecimal valorPago) { this.valorPago = valorPago; }
    public LocalDate getDataPagamento() { return dataPagamento; }
    public void setDataPagamento(LocalDate dataPagamento) { this.dataPagamento = dataPagamento; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
}
