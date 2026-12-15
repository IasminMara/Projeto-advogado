package com.projetoadvogado.financeiro.domain;

import com.projetoadvogado.shared.audit.EntidadeBaseEscritorio;
import jakarta.persistence.*;

@Entity
@Table(name = "categorias_financeiras")
public class CategoriaFinanceira extends EntidadeBaseEscritorio {

    public enum Tipo { RECEITA, DESPESA }

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "categoria_pai_id")
    private CategoriaFinanceira categoriaPai;

    @Column(name = "codigo", nullable = false, length = 30)
    private String codigo;

    @Column(name = "nome", nullable = false, length = 120)
    private String nome;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 20)
    private Tipo tipo;

    @Column(name = "ativo", nullable = false)
    private boolean ativo = true;

    public CategoriaFinanceira getCategoriaPai() { return categoriaPai; }
    public void setCategoriaPai(CategoriaFinanceira categoriaPai) { this.categoriaPai = categoriaPai; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public Tipo getTipo() { return tipo; }
    public void setTipo(Tipo tipo) { this.tipo = tipo; }
    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
}
