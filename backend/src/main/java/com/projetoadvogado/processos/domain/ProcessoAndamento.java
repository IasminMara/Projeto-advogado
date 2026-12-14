package com.projetoadvogado.processos.domain;

import com.projetoadvogado.shared.audit.BaseTenantEntity;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "processo_andamentos")
public class ProcessoAndamento extends BaseTenantEntity {

    public enum Origem { MANUAL, TRIBUNAL_SYNC }

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "processo_id", nullable = false)
    private Processo processo;

    @Column(name = "data_andamento", nullable = false)
    private Instant dataAndamento;

    @Column(name = "titulo", nullable = false, length = 200)
    private String titulo;

    @Column(name = "descricao", columnDefinition = "text")
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(name = "origem", nullable = false, length = 30)
    private Origem origem = Origem.MANUAL;

    @Column(name = "criado_por_usuario_id")
    private UUID criadoPorUsuarioId;

    public Processo getProcesso() { return processo; }
    public void setProcesso(Processo processo) { this.processo = processo; }
    public Instant getDataAndamento() { return dataAndamento; }
    public void setDataAndamento(Instant dataAndamento) { this.dataAndamento = dataAndamento; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public Origem getOrigem() { return origem; }
    public void setOrigem(Origem origem) { this.origem = origem; }
    public UUID getCriadoPorUsuarioId() { return criadoPorUsuarioId; }
    public void setCriadoPorUsuarioId(UUID criadoPorUsuarioId) { this.criadoPorUsuarioId = criadoPorUsuarioId; }
}
