package com.projetoadvogado.financeiro.domain;

import com.projetoadvogado.shared.audit.BaseTenantEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;

@Entity
@Table(name = "fornecedores")
public class Fornecedor extends BaseTenantEntity {

    @Column(name = "razao_social", nullable = false, length = 200)
    private String razaoSocial;

    @Column(name = "nome_fantasia", length = 200)
    private String nomeFantasia;

    @Column(name = "cpf_cnpj", nullable = false, length = 18)
    private String cpfCnpj;

    @Column(name = "email", length = 180)
    private String email;

    @Column(name = "telefone", length = 30)
    private String telefone;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "dados_bancarios", columnDefinition = "json")
    private Map<String, Object> dadosBancarios;

    @Column(name = "ativo", nullable = false)
    private boolean ativo = true;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    public String getRazaoSocial() { return razaoSocial; }
    public void setRazaoSocial(String razaoSocial) { this.razaoSocial = razaoSocial; }
    public String getNomeFantasia() { return nomeFantasia; }
    public void setNomeFantasia(String nomeFantasia) { this.nomeFantasia = nomeFantasia; }
    public String getCpfCnpj() { return cpfCnpj; }
    public void setCpfCnpj(String cpfCnpj) { this.cpfCnpj = cpfCnpj; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone; }
    public Map<String, Object> getDadosBancarios() { return dadosBancarios; }
    public void setDadosBancarios(Map<String, Object> dadosBancarios) { this.dadosBancarios = dadosBancarios; }
    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
    public Instant getDeletedAt() { return deletedAt; }
    public void setDeletedAt(Instant deletedAt) { this.deletedAt = deletedAt; }
}
