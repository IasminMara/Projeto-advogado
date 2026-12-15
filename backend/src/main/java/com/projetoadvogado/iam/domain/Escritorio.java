package com.projetoadvogado.iam.domain;

import com.projetoadvogado.shared.audit.EntidadeBaseAuditoria;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "escritorios")
public class Escritorio extends EntidadeBaseAuditoria {

    @Column(name = "razao_social", nullable = false, length = 200)
    private String razaoSocial;

    @Column(name = "nome_fantasia", length = 200)
    private String nomeFantasia;

    @Column(name = "cnpj", nullable = false, unique = true, length = 18)
    private String cnpj;

    @Column(name = "oab_sociedade", length = 40)
    private String oabSociedade;

    @Column(name = "plano", nullable = false, length = 40)
    private String plano = "INICIAL";

    @Column(name = "status", nullable = false, length = 30)
    private String status = "ATIVO";

    public String getRazaoSocial() { return razaoSocial; }
    public void setRazaoSocial(String razaoSocial) { this.razaoSocial = razaoSocial; }
    public String getNomeFantasia() { return nomeFantasia; }
    public void setNomeFantasia(String nomeFantasia) { this.nomeFantasia = nomeFantasia; }
    public String getCnpj() { return cnpj; }
    public void setCnpj(String cnpj) { this.cnpj = cnpj; }
    public String getOabSociedade() { return oabSociedade; }
    public void setOabSociedade(String oabSociedade) { this.oabSociedade = oabSociedade; }
    public String getPlano() { return plano; }
    public void setPlano(String plano) { this.plano = plano; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
