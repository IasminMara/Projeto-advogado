package com.projetoadvogado.processos.domain;

import com.projetoadvogado.rh.domain.Funcionario;
import com.projetoadvogado.shared.audit.EntidadeBaseEscritorio;
import jakarta.persistence.*;

@Entity
@Table(name = "processo_responsaveis")
public class ProcessoResponsavel extends EntidadeBaseEscritorio {

    public enum Papel { RESPONSAVEL, CO_RESPONSAVEL, ESTAGIARIO }

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "processo_id", nullable = false)
    private Processo processo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "funcionario_id", nullable = false)
    private Funcionario funcionario;

    @Enumerated(EnumType.STRING)
    @Column(name = "papel", nullable = false, length = 30)
    private Papel papel = Papel.CO_RESPONSAVEL;

    public Processo getProcesso() { return processo; }
    public void setProcesso(Processo processo) { this.processo = processo; }
    public Funcionario getFuncionario() { return funcionario; }
    public void setFuncionario(Funcionario funcionario) { this.funcionario = funcionario; }
    public Papel getPapel() { return papel; }
    public void setPapel(Papel papel) { this.papel = papel; }
}
