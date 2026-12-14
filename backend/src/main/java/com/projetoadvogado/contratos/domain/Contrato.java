package com.projetoadvogado.contratos.domain;

import com.projetoadvogado.clientes.domain.Cliente;
import com.projetoadvogado.rh.domain.Funcionario;
import com.projetoadvogado.shared.audit.BaseTenantEntity;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "contratos")
public class Contrato extends BaseTenantEntity {

    public enum TipoContrato {
        HONORARIOS_CLIENTE, FORNECEDOR_SERVICO, PRESTACAO_TERCEIRO_PJ, CORRESPONDENTE
    }

    public enum ModalidadeCobranca {
        FIXO_MENSAL, EXITO, POR_HORA, PARCELADO, MISTO
    }

    public enum Status {
        RASCUNHO, EM_ASSINATURA, ATIVO, SUSPENSO, ENCERRADO, CANCELADO
    }

    @Column(name = "numero_contrato", nullable = false, length = 60)
    private String numeroContrato;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_contrato", nullable = false, length = 40)
    private TipoContrato tipoContrato;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "funcionario_id")
    private Funcionario funcionario;

    @Column(name = "titulo", nullable = false, length = 200)
    private String titulo;

    @Column(name = "objeto", columnDefinition = "text")
    private String objeto;

    @Enumerated(EnumType.STRING)
    @Column(name = "modalidade_cobranca", nullable = false, length = 30)
    private ModalidadeCobranca modalidadeCobranca;

    @Column(name = "valor_total", nullable = false, precision = 15, scale = 2)
    private BigDecimal valorTotal = BigDecimal.ZERO;

    @Column(name = "percentual_exito", precision = 5, scale = 2)
    private BigDecimal percentualExito;

    @Column(name = "data_inicio", nullable = false)
    private LocalDate dataInicio;

    @Column(name = "data_fim")
    private LocalDate dataFim;

    @Column(name = "renovacao_automatica", nullable = false)
    private boolean renovacaoAutomatica = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private Status status = Status.ATIVO;

    @Column(name = "documento_storage_key", length = 500)
    private String documentoStorageKey;

    @Column(name = "observacoes", columnDefinition = "text")
    private String observacoes;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    public String getNumeroContrato() { return numeroContrato; }
    public void setNumeroContrato(String numeroContrato) { this.numeroContrato = numeroContrato; }
    public TipoContrato getTipoContrato() { return tipoContrato; }
    public void setTipoContrato(TipoContrato tipoContrato) { this.tipoContrato = tipoContrato; }
    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }
    public Funcionario getFuncionario() { return funcionario; }
    public void setFuncionario(Funcionario funcionario) { this.funcionario = funcionario; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getObjeto() { return objeto; }
    public void setObjeto(String objeto) { this.objeto = objeto; }
    public ModalidadeCobranca getModalidadeCobranca() { return modalidadeCobranca; }
    public void setModalidadeCobranca(ModalidadeCobranca modalidadeCobranca) { this.modalidadeCobranca = modalidadeCobranca; }
    public BigDecimal getValorTotal() { return valorTotal; }
    public void setValorTotal(BigDecimal valorTotal) { this.valorTotal = valorTotal; }
    public BigDecimal getPercentualExito() { return percentualExito; }
    public void setPercentualExito(BigDecimal percentualExito) { this.percentualExito = percentualExito; }
    public LocalDate getDataInicio() { return dataInicio; }
    public void setDataInicio(LocalDate dataInicio) { this.dataInicio = dataInicio; }
    public LocalDate getDataFim() { return dataFim; }
    public void setDataFim(LocalDate dataFim) { this.dataFim = dataFim; }
    public boolean isRenovacaoAutomatica() { return renovacaoAutomatica; }
    public void setRenovacaoAutomatica(boolean renovacaoAutomatica) { this.renovacaoAutomatica = renovacaoAutomatica; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public String getDocumentoStorageKey() { return documentoStorageKey; }
    public void setDocumentoStorageKey(String documentoStorageKey) { this.documentoStorageKey = documentoStorageKey; }
    public String getObservacoes() { return observacoes; }
    public void setObservacoes(String observacoes) { this.observacoes = observacoes; }
    public Instant getDeletedAt() { return deletedAt; }
    public void setDeletedAt(Instant deletedAt) { this.deletedAt = deletedAt; }
}
