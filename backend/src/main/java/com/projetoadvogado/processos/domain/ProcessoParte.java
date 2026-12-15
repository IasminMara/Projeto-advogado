package com.projetoadvogado.processos.domain;

import com.projetoadvogado.clientes.domain.Cliente;
import com.projetoadvogado.shared.audit.EntidadeBaseEscritorio;
import jakarta.persistence.*;

@Entity
@Table(name = "processo_partes")
public class ProcessoParte extends EntidadeBaseEscritorio {

    public enum Papel {
        AUTOR, REU, TERCEIRO_INTERESSADO, TESTEMUNHA, ADVOGADO_CONTRARIO
    }

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "processo_id", nullable = false)
    private Processo processo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;

    @Column(name = "nome", nullable = false, length = 200)
    private String nome;

    @Column(name = "cpf_cnpj", length = 18)
    private String cpfCnpj;

    @Enumerated(EnumType.STRING)
    @Column(name = "papel", nullable = false, length = 30)
    private Papel papel;

    @Column(name = "advogado_nome", length = 200)
    private String advogadoNome;

    @Column(name = "advogado_oab", length = 40)
    private String advogadoOab;

    @Column(name = "principal", nullable = false)
    private boolean principal = false;

    public Processo getProcesso() { return processo; }
    public void setProcesso(Processo processo) { this.processo = processo; }
    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getCpfCnpj() { return cpfCnpj; }
    public void setCpfCnpj(String cpfCnpj) { this.cpfCnpj = cpfCnpj; }
    public Papel getPapel() { return papel; }
    public void setPapel(Papel papel) { this.papel = papel; }
    public String getAdvogadoNome() { return advogadoNome; }
    public void setAdvogadoNome(String advogadoNome) { this.advogadoNome = advogadoNome; }
    public String getAdvogadoOab() { return advogadoOab; }
    public void setAdvogadoOab(String advogadoOab) { this.advogadoOab = advogadoOab; }
    public boolean isPrincipal() { return principal; }
    public void setPrincipal(boolean principal) { this.principal = principal; }
}
