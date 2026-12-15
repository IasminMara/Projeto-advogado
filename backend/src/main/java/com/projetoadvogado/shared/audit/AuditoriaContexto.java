package com.projetoadvogado.shared.audit;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.UUID;

/**
 * Resolve automaticamente o usuario autenticado (JWT) e o endereco IP
 * da requisicao HTTP atual para preenchimento automatico de autoria e IP
 * em todas as entidades JPA.
 */
public final class AuditoriaContexto {

    private static final int TAMANHO_MAXIMO_IP = 64;

    private AuditoriaContexto() {
    }

    public static UUID usuarioAtualId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
            String subject = jwt.getSubject();
            if (subject != null && !subject.isBlank()) {
                return UUID.fromString(subject);
            }
        }
        return null;
    }

    public static String ipAtual() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest req = attrs.getRequest();
            String forwarded = req.getHeader("X-Forwarded-For");
            String ip = (forwarded != null && !forwarded.isBlank())
                    ? forwarded.split(",")[0].trim()
                    : req.getRemoteAddr();
            if (ip != null && ip.length() > TAMANHO_MAXIMO_IP) {
                return ip.substring(0, TAMANHO_MAXIMO_IP);
            }
            return ip;
        }
        return null;
    }
}
