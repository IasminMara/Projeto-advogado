package com.projetoadvogado.rh.domain;

import com.projetoadvogado.shared.tenancy.TenantContext;
import jakarta.persistence.*;
import org.hibernate.annotations.TenantId;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "funcionario_historico_remuneracao")
public class FuncionarioHistoricoRemuneracao {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @TenantId
    @Column(name = "escritorio_id", nullable = false, updatable = false)
    private UUID escritorioId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "funcionario_id", nullable = false)
    private Funcionario funcionario;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cargo_id")
    private Cargo cargo;

    @Column(name = "valor_anterior", nullable = false, precision = 15, scale = 2)
    private BigDecimal valorAnterior;

    @Column(name = "valor_novo", nullable = false, precision = 15, scale = 2)
    private BigDecimal valorNovo;

    @Column(name = "data_vigencia", nullable = false)
    private LocalDate dataVigencia;

    @Column(name = "motivo", length = 255)
    private String motivo;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (this.id == null) {
            this.id = UUID.randomUUID();
        }
        if (this.escritorioId == null) {
            this.escritorioId = TenantContext.requireCurrentTenant();
        }
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    public UUID getId() { return id; }
    public Funcionario getFuncionario() { return funcionario; }
    public void setFuncionario(Funcionario funcionario) { this.funcionario = funcionario; }
    public Cargo getCargo() { return cargo; }
    public void setCargo(Cargo cargo) { this.cargo = cargo; }
    public BigDecimal getValorAnterior() { return valorAnterior; }
    public void setValorAnterior(BigDecimal valorAnterior) { this.valorAnterior = valorAnterior; }
    public BigDecimal getValorNovo() { return valorNovo; }
    public void setValorNovo(BigDecimal valorNovo) { this.valorNovo = valorNovo; }
    public LocalDate getDataVigencia() { return dataVigencia; }
    public void setDataVigencia(LocalDate dataVigencia) { this.dataVigencia = dataVigencia; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
    public Instant getCreatedAt() { return createdAt; }
}
