package com.projetoadvogado.shared.tenancy;

import java.util.UUID;

public final class TenantContext {

    public static final UUID SYSTEM_TENANT = new UUID(0L, 0L);

    private static final ThreadLocal<UUID> CURRENT_TENANT = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void setCurrentTenant(UUID tenantId) {
        CURRENT_TENANT.set(tenantId);
    }

    public static UUID getCurrentTenant() {
        return CURRENT_TENANT.get();
    }

    public static UUID requireCurrentTenant() {
        UUID tenant = CURRENT_TENANT.get();
        if (tenant == null) {
            throw new IllegalStateException("Contexto de tenant (escritorio) nao definido na requisicao atual.");
        }
        return tenant;
    }

    public static void clear() {
        CURRENT_TENANT.remove();
    }
}
