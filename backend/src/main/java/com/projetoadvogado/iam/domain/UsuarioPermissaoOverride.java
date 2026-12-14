package com.projetoadvogado.iam.domain;

import com.projetoadvogado.shared.tenancy.TenantContext;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import org.hibernate.annotations.TenantId;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "usuario_permissoes_override")
public class UsuarioPermissaoOverride {

    public enum Efeito {
        ALLOW, DENY
    }

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @TenantId
    @Column(name = "escritorio_id", nullable = false, updatable = false)
    private UUID escritorioId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "permissao_id", nullable = false)
    private Permissao permissao;

    @Enumerated(EnumType.STRING)
    @Column(name = "efeito", nullable = false, length = 10)
    private Efeito efeito;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (this.id == null) {
            this.id = UUID.randomUUID();
        }
        if (this.escritorioId == null) {
            this.escritorioId = TenantContext.requireCurrentTenant();
        }
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getEscritorioId() { return escritorioId; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public Permissao getPermissao() { return permissao; }
    public void setPermissao(Permissao permissao) { this.permissao = permissao; }
    public Efeito getEfeito() { return efeito; }
    public void setEfeito(Efeito efeito) { this.efeito = efeito; }
    public Instant getCreatedAt() { return createdAt; }
}
