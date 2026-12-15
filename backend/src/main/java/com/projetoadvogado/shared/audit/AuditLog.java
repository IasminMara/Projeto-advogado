package com.projetoadvogado.shared.audit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "audit_logs")
public class AuditLog extends BaseImmutableTenantEntity {

    @Column(name = "usuario_id")
    private UUID usuarioId;

    @Column(name = "entidade", nullable = false, length = 100)
    private String entidade;

    @Column(name = "entidade_id")
    private UUID entidadeId;

    @Column(name = "acao", nullable = false, length = 50)
    private String acao;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "dados_antes", columnDefinition = "json")
    private Map<String, Object> dadosAntes;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "dados_depois", columnDefinition = "json")
    private Map<String, Object> dadosDepois;

    @Column(name = "ip", length = 64)
    private String ip;

    public UUID getUsuarioId() { return usuarioId; }
    public void setUsuarioId(UUID usuarioId) { this.usuarioId = usuarioId; }
    public String getEntidade() { return entidade; }
    public void setEntidade(String entidade) { this.entidade = entidade; }
    public UUID getEntidadeId() { return entidadeId; }
    public void setEntidadeId(UUID entidadeId) { this.entidadeId = entidadeId; }
    public String getAcao() { return acao; }
    public void setAcao(String acao) { this.acao = acao; }
    public Map<String, Object> getDadosAntes() { return dadosAntes; }
    public void setDadosAntes(Map<String, Object> dadosAntes) { this.dadosAntes = dadosAntes; }
    public Map<String, Object> getDadosDepois() { return dadosDepois; }
    public void setDadosDepois(Map<String, Object> dadosDepois) { this.dadosDepois = dadosDepois; }
    public String getIp() { return ip; }
    public void setIp(String ip) { this.ip = ip; }
}
