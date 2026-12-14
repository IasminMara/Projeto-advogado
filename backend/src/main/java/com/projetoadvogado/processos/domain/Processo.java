package com.projetoadvogado.processos.domain;

import com.projetoadvogado.clientes.domain.Cliente;
import com.projetoadvogado.contratos.domain.Contrato;
import com.projetoadvogado.rh.domain.Funcionario;
import com.projetoadvogado.shared.audit.BaseTenantEntity;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "processos")
public class Processo extends BaseTenantEntity {

    public enum AreaDireito {
        CIVEL, TRABALHISTA, TRIBUTARIO, PENAL, EMPRESARIAL, PREVIDENCIARIO, FAMILIA, OUTRO
    }

    public enum Status {
        ATIVO, SUSPENSO, ARQUIVADO, ENCERRADO_EXITO, ENCERRADO_PERDA, ACORDO
    }

    public enum RiscoPerda {
        PROVAVEL, POSSIVEL, REMOTO
    }

    @Column(name = "numero_cnj", nullable = false, length = 30)
    private String numeroCnj;

    @Column(name = "titulo", nullable = false, length = 200)
    private String titulo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contrato_id")
    private Contrato contrato;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "advogado_responsavel_id")
    private Funcionario advogadoResponsavel;

    @Enumerated(EnumType.STRING)
    @Column(name = "area_direito", nullable = false, length = 40)
    private AreaDireito areaDireito;

    @Column(name = "tribunal", length = 80)
    private String tribunal;

    @Column(name = "vara_orgao", length = 120)
    private String varaOrgao;

    @Column(name = "comarca", length = 100)
    private String comarca;

    @Column(name = "uf", length = 2)
    private String uf;

    @Column(name = "fase_atual", length = 80)
    private String faseAtual;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private Status status = Status.ATIVO;

    @Column(name = "valor_causa", precision = 15, scale = 2)
    private BigDecimal valorCausa;

    @Enumerated(EnumType.STRING)
    @Column(name = "risco_perda", length = 20)
    private RiscoPerda riscoPerda;

    @Column(name = "data_distribuicao")
    private LocalDate dataDistribuicao;

    @Column(name = "segredo_justica", nullable = false)
    private boolean segredoJustica = false;

    @Column(name = "observacoes", columnDefinition = "text")
    private String observacoes;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    public String getNumeroCnj() { return numeroCnj; }
    public void setNumeroCnj(String numeroCnj) { this.numeroCnj = numeroCnj; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }
    public Contrato getContrato() { return contrato; }
    public void setContrato(Contrato contrato) { this.contrato = contrato; }
    public Funcionario getAdvogadoResponsavel() { return advogadoResponsavel; }
    public void setAdvogadoResponsavel(Funcionario advogadoResponsavel) { this.advogadoResponsavel = advogadoResponsavel; }
    public AreaDireito getAreaDireito() { return areaDireito; }
    public void setAreaDireito(AreaDireito areaDireito) { this.areaDireito = areaDireito; }
    public String getTribunal() { return tribunal; }
    public void setTribunal(String tribunal) { this.tribunal = tribunal; }
    public String getVaraOrgao() { return varaOrgao; }
    public void setVaraOrgao(String varaOrgao) { this.varaOrgao = varaOrgao; }
    public String getComarca() { return comarca; }
    public void setComarca(String comarca) { this.comarca = comarca; }
    public String getUf() { return uf; }
    public void setUf(String uf) { this.uf = uf; }
    public String getFaseAtual() { return faseAtual; }
    public void setFaseAtual(String faseAtual) { this.faseAtual = faseAtual; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public BigDecimal getValorCausa() { return valorCausa; }
    public void setValorCausa(BigDecimal valorCausa) { this.valorCausa = valorCausa; }
    public RiscoPerda getRiscoPerda() { return riscoPerda; }
    public void setRiscoPerda(RiscoPerda riscoPerda) { this.riscoPerda = riscoPerda; }
    public LocalDate getDataDistribuicao() { return dataDistribuicao; }
    public void setDataDistribuicao(LocalDate dataDistribuicao) { this.dataDistribuicao = dataDistribuicao; }
    public boolean isSegredoJustica() { return segredoJustica; }
    public void setSegredoJustica(boolean segredoJustica) { this.segredoJustica = segredoJustica; }
    public String getObservacoes() { return observacoes; }
    public void setObservacoes(String observacoes) { this.observacoes = observacoes; }
    public Instant getDeletedAt() { return deletedAt; }
    public void setDeletedAt(Instant deletedAt) { this.deletedAt = deletedAt; }
}
