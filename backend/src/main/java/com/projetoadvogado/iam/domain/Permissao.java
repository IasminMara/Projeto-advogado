package com.projetoadvogado.iam.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "permissoes")
public class Permissao {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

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

    public UUID getId() { return id; }
    public String getCodigo() { return codigo; }
    public String getModulo() { return modulo; }
    public String getRecurso() { return recurso; }
    public String getAcao() { return acao; }
    public String getDescricao() { return descricao; }
}
