package com.projetoadvogado.financeiro.domain;

import com.projetoadvogado.clientes.domain.Cliente;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "contas_a_receber")
public class ContaReceber extends BaseTituloFinanceiro {

    public enum Status { PENDENTE, RECEBIDO, PARCIAL, ATRASADO, CANCELADO }

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;

    @Column(name = "valor_recebido", nullable = false, precision = 15, scale = 2)
    private BigDecimal valorRecebido = BigDecimal.ZERO;

    @Column(name = "data_recebimento")
    private LocalDate dataRecebimento;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private Status status = Status.PENDENTE;

    public BigDecimal getSaldoEmAberto() {
        BigDecimal saldo = getValorOriginal().subtract(valorRecebido);
        return saldo.compareTo(BigDecimal.ZERO) > 0 ? saldo : BigDecimal.ZERO;
    }

    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }
    public BigDecimal getValorRecebido() { return valorRecebido; }
    public void setValorRecebido(BigDecimal valorRecebido) { this.valorRecebido = valorRecebido; }
    public LocalDate getDataRecebimento() { return dataRecebimento; }
    public void setDataRecebimento(LocalDate dataRecebimento) { this.dataRecebimento = dataRecebimento; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
}
