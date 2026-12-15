package com.projetoadvogado.shared.audit;

import com.projetoadvogado.shared.security.AuthenticatedUser;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class AuditService {

    public record AuditLogResponse(
            UUID id,
            UUID usuarioId,
            String entidade,
            UUID entidadeId,
            String acao,
            Map<String, Object> dadosAntes,
            Map<String, Object> dadosDepois,
            String ip,
            Instant createdAt
    ) {
    }

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void registrar(
            String entidade,
            UUID entidadeId,
            String acao,
            Map<String, Object> dadosAntes,
            Map<String, Object> dadosDepois
    ) {
        AuditLog log = new AuditLog();
        log.setUsuarioId(resolveUsuarioId());
        log.setEntidade(entidade);
        log.setEntidadeId(entidadeId);
        log.setAcao(acao);
        log.setDadosAntes(dadosAntes);
        log.setDadosDepois(dadosDepois);
        log.setIp(resolveClientIp());
        auditLogRepository.save(log);
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> listar(String entidade) {
        List<AuditLog> logs = (entidade != null && !entidade.isBlank())
                ? auditLogRepository.findTop100ByEntidadeIgnoreCaseOrderByCreatedAtDesc(entidade.trim())
                : auditLogRepository.findTop100ByOrderByCreatedAtDesc();

        return logs.stream()
                .map(l -> new AuditLogResponse(
                        l.getId(), l.getUsuarioId(), l.getEntidade(), l.getEntidadeId(),
                        l.getAcao(), l.getDadosAntes(), l.getDadosDepois(), l.getIp(), l.getCreatedAt()))
                .toList();
    }

    private UUID resolveUsuarioId() {
        try {
            return AuthenticatedUser.currentUserId();
        } catch (IllegalStateException ex) {
            return null;
        }
    }

    private String resolveClientIp() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest req = attrs.getRequest();
            String forwarded = req.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return forwarded.split(",")[0].trim();
            }
            return req.getRemoteAddr();
        }
        return null;
    }
}
