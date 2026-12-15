package com.projetoadvogado.iam.domain;

import com.projetoadvogado.shared.audit.EntidadeBaseAuditoria;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "permissoes")
public class Permissao extends EntidadeBaseAuditoria {

    @Column(name = "codigo", nullable = false, unique = true, length = 100)
    private String codigo;

    @Column(name = "modulo", nullable = false, length = 50)
    private String modulo;

    @Column(name = "recurso", nullable = false, length = 50)
    private String recurso;

    @Column(name = "acao", nullable = false, length = 50)
    private String acao;

    @Column(name = "descricao", nullable = false, length = 255)
    private String descricao;

    public String getCodigo() { return codigo; }
    public String getModulo() { return modulo; }
    public String getRecurso() { return recurso; }
    public String getAcao() { return acao; }
    public String getDescricao() { return descricao; }
}
