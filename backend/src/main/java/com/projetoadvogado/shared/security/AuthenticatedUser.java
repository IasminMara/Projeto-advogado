package com.projetoadvogado.shared.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.UUID;

public final class AuthenticatedUser {

    private AuthenticatedUser() {
    }

    public static UUID currentUserId() {
        return UUID.fromString(requireJwt().getSubject());
    }

    public static UUID currentTenantId() {
        return UUID.fromString(requireJwt().getClaimAsString("tenant_id"));
    }

    public static String currentEmail() {
        return requireJwt().getClaimAsString("email");
    }

    public static List<String> currentPermissions() {
        List<String> perms = requireJwt().getClaimAsStringList("permissions");
        return perms != null ? perms : List.of();
    }

    public static boolean hasPermission(String permissionCode) {
        return currentPermissions().contains(permissionCode);
    }

    private static Jwt requireJwt() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Jwt jwt)) {
            throw new IllegalStateException("Usuario nao autenticado via JWT.");
        }
        return jwt;
    }
}
