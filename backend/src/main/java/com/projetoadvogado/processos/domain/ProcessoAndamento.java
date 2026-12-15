package com.projetoadvogado.processos.domain;

import com.projetoadvogado.shared.audit.EntidadeBaseEscritorio;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "processo_andamentos")
public class ProcessoAndamento extends EntidadeBaseEscritorio {

    public enum Origem { MANUAL, SINCRONIZACAO_TRIBUNAL }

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
}
