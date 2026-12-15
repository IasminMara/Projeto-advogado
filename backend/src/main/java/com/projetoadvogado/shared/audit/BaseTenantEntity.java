package com.projetoadvogado.shared.audit;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PreUpdate;

import java.time.Instant;

@MappedSuperclass
public abstract class BaseTenantEntity extends BaseImmutableTenantEntity {

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Override
    protected void onCreate() {
        super.onCreate();
        this.updatedAt = getCreatedAt();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
