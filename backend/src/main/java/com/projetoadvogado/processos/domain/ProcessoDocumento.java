package com.projetoadvogado.processos.domain;

import com.projetoadvogado.shared.audit.EntidadeBaseEscritorio;
import jakarta.persistence.*;

@Entity
@Table(name = "processo_documentos")
public class ProcessoDocumento extends EntidadeBaseEscritorio {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "processo_id", nullable = false)
    private Processo processo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "andamento_id")
    private ProcessoAndamento andamento;

    @Column(name = "nome_arquivo", nullable = false, length = 255)
    private String nomeArquivo;

    @Column(name = "tipo_peca", nullable = false, length = 60)
    private String tipoPeca;

    @Column(name = "chave_arquivo", nullable = false, length = 500)
    private String chaveArquivo;

    @Column(name = "tipo_conteudo", length = 120)
    private String tipoConteudo;

    @Column(name = "tamanho_em_bytes")
    private Long tamanhoEmBytes;

    @Column(name = "visivel_cliente", nullable = false)
    private boolean visivelCliente = true;

    public Processo getProcesso() { return processo; }
    public void setProcesso(Processo processo) { this.processo = processo; }
    public ProcessoAndamento getAndamento() { return andamento; }
    public void setAndamento(ProcessoAndamento andamento) { this.andamento = andamento; }
    public String getNomeArquivo() { return nomeArquivo; }
    public void setNomeArquivo(String nomeArquivo) { this.nomeArquivo = nomeArquivo; }
    public String getTipoPeca() { return tipoPeca; }
    public void setTipoPeca(String tipoPeca) { this.tipoPeca = tipoPeca; }
    public String getChaveArquivo() { return chaveArquivo; }
    public void setChaveArquivo(String chaveArquivo) { this.chaveArquivo = chaveArquivo; }
    public String getTipoConteudo() { return tipoConteudo; }
    public void setTipoConteudo(String tipoConteudo) { this.tipoConteudo = tipoConteudo; }
    public Long getTamanhoEmBytes() { return tamanhoEmBytes; }
    public void setTamanhoEmBytes(Long tamanhoEmBytes) { this.tamanhoEmBytes = tamanhoEmBytes; }
    public boolean isVisivelCliente() { return visivelCliente; }
    public void setVisivelCliente(boolean visivelCliente) { this.visivelCliente = visivelCliente; }
}
