package com.projetoadvogado.iam.domain;

import com.projetoadvogado.shared.audit.EntidadeBaseEscritorio;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "grupo_permissoes")
public class GrupoPermissao extends EntidadeBaseEscritorio {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "grupo_id", nullable = false)
    private Grupo grupo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "permissao_id", nullable = false)
    private Permissao permissao;

    protected GrupoPermissao() {
    }

    public GrupoPermissao(Grupo grupo, Permissao permissao) {
        this.grupo = grupo;
        this.permissao = permissao;
    }

    public Grupo getGrupo() { return grupo; }
    public Permissao getPermissao() { return permissao; }
}
