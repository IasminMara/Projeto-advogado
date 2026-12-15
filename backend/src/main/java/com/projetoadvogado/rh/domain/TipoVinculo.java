package com.projetoadvogado.rh.domain;

import com.projetoadvogado.shared.audit.EntidadeBaseEscritorio;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "tipos_vinculo")
public class TipoVinculo extends EntidadeBaseEscritorio {

    @Column(name = "codigo", nullable = false, length = 40)
    private String codigo;

    @Column(name = "nome", nullable = false, length = 100)
    private String nome;

    @Column(name = "gera_folha_clt", nullable = false)
    private boolean geraFolhaClt = false;

    @Column(name = "exige_nf", nullable = false)
    private boolean exigeNf = false;

    @Column(name = "ativo", nullable = false)
    private boolean ativo = true;

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public boolean isGeraFolhaClt() { return geraFolhaClt; }
    public void setGeraFolhaClt(boolean geraFolhaClt) { this.geraFolhaClt = geraFolhaClt; }
    public boolean isExigeNf() { return exigeNf; }
    public void setExigeNf(boolean exigeNf) { this.exigeNf = exigeNf; }
    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
}
