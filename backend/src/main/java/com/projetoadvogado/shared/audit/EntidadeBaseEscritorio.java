package com.projetoadvogado.shared.audit;

import com.projetoadvogado.shared.tenancy.TenantContext;
import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import org.hibernate.annotations.TenantId;

import java.util.UUID;

/**
 * Superclasse JPA para todas as entidades vinculadas a um escritorio (Multi-Escritorio / SaaS).
 * Herda UUID + autoria completa (criado/atualizado/excluido + IPs) de EntidadeBaseAuditoria.
 */
@MappedSuperclass
public abstract class EntidadeBaseEscritorio extends EntidadeBaseAuditoria {

    @TenantId
    @Column(name = "escritorio_id", nullable = false, updatable = false)
    private UUID escritorioId;

    @Override
    protected void aoCriar() {
        super.aoCriar();
        if (this.escritorioId == null) {
            this.escritorioId = TenantContext.requireCurrentTenant();
        }
    }

    public UUID getEscritorioId() { return escritorioId; }
    public void setEscritorioId(UUID escritorioId) { this.escritorioId = escritorioId; }
}
