package com.projetoadvogado.rh.domain;

import com.projetoadvogado.shared.audit.BaseTenantEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;

@Entity
@Table(name = "funcionarios")
public class Funcionario extends BaseTenantEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tipo_vinculo_id", nullable = false)
    private TipoVinculo tipoVinculo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "departamento_id")
    private Departamento departamento;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cargo_id")
    private Cargo cargo;

    @Column(name = "nome_completo", nullable = false, length = 180)
    private String nomeCompleto;

    @Column(name = "cpf_cnpj", nullable = false, length = 18)
    private String cpfCnpj;

    @Column(name = "rg", length = 30)
    private String rg;

    @Column(name = "data_nascimento")
    private LocalDate dataNascimento;

    @Column(name = "oab_numero", length = 30)
    private String oabNumero;

    @Column(name = "oab_uf", length = 2)
    private String oabUf;

    @Column(name = "email_pessoal", length = 180)
    private String emailPessoal;

    @Column(name = "telefone", length = 30)
    private String telefone;

    @Column(name = "data_admissao", nullable = false)
    private LocalDate dataAdmissao;

    @Column(name = "data_demissao")
    private LocalDate dataDemissao;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private FuncionarioStatus status = FuncionarioStatus.ATIVO;

    @Column(name = "remuneracao_base", nullable = false, precision = 15, scale = 2)
    private BigDecimal remuneracaoBase = BigDecimal.ZERO;

    @Column(name = "dia_pagamento")
    private Integer diaPagamento;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "dados_bancarios", columnDefinition = "json")
    private Map<String, Object> dadosBancarios;

    @Column(name = "observacoes", columnDefinition = "text")
    private String observacoes;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    public TipoVinculo getTipoVinculo() { return tipoVinculo; }
    public void setTipoVinculo(TipoVinculo tipoVinculo) { this.tipoVinculo = tipoVinculo; }
    public Departamento getDepartamento() { return departamento; }
    public void setDepartamento(Departamento departamento) { this.departamento = departamento; }
    public Cargo getCargo() { return cargo; }
    public void setCargo(Cargo cargo) { this.cargo = cargo; }
    public String getNomeCompleto() { return nomeCompleto; }
    public void setNomeCompleto(String nomeCompleto) { this.nomeCompleto = nomeCompleto; }
    public String getCpfCnpj() { return cpfCnpj; }
    public void setCpfCnpj(String cpfCnpj) { this.cpfCnpj = cpfCnpj; }
    public String getRg() { return rg; }
    public void setRg(String rg) { this.rg = rg; }
    public LocalDate getDataNascimento() { return dataNascimento; }
    public void setDataNascimento(LocalDate dataNascimento) { this.dataNascimento = dataNascimento; }
    public String getOabNumero() { return oabNumero; }
    public void setOabNumero(String oabNumero) { this.oabNumero = oabNumero; }
    public String getOabUf() { return oabUf; }
    public void setOabUf(String oabUf) { this.oabUf = oabUf; }
    public String getEmailPessoal() { return emailPessoal; }
    public void setEmailPessoal(String emailPessoal) { this.emailPessoal = emailPessoal; }
    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone; }
    public LocalDate getDataAdmissao() { return dataAdmissao; }
    public void setDataAdmissao(LocalDate dataAdmissao) { this.dataAdmissao = dataAdmissao; }
    public LocalDate getDataDemissao() { return dataDemissao; }
    public void setDataDemissao(LocalDate dataDemissao) { this.dataDemissao = dataDemissao; }
    public FuncionarioStatus getStatus() { return status; }
    public void setStatus(FuncionarioStatus status) { this.status = status; }
    public BigDecimal getRemuneracaoBase() { return remuneracaoBase; }
    public void setRemuneracaoBase(BigDecimal remuneracaoBase) { this.remuneracaoBase = remuneracaoBase; }
    public Integer getDiaPagamento() { return diaPagamento; }
    public void setDiaPagamento(Integer diaPagamento) { this.diaPagamento = diaPagamento; }
    public Map<String, Object> getDadosBancarios() { return dadosBancarios; }
    public void setDadosBancarios(Map<String, Object> dadosBancarios) { this.dadosBancarios = dadosBancarios; }
    public String getObservacoes() { return observacoes; }
    public void setObservacoes(String observacoes) { this.observacoes = observacoes; }
    public Instant getDeletedAt() { return deletedAt; }
    public void setDeletedAt(Instant deletedAt) { this.deletedAt = deletedAt; }
}
