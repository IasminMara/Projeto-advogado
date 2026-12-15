package com.projetoadvogado.shared.audit;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
            String ipCriacao,
            Instant criadoEm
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
        log.setUsuarioId(AuditoriaContexto.usuarioAtualId());
        log.setEntidade(entidade);
        log.setEntidadeId(entidadeId);
        log.setAcao(acao);
        log.setDadosAntes(dadosAntes);
        log.setDadosDepois(dadosDepois);
        log.setIpCriacao(AuditoriaContexto.ipAtual());
        auditLogRepository.save(log);
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> listar(String entidade) {
        List<AuditLog> logs = (entidade != null && !entidade.isBlank())
                ? auditLogRepository.findTop100ByEntidadeIgnoreCaseOrderByCriadoEmDesc(entidade.trim())
                : auditLogRepository.findTop100ByOrderByCriadoEmDesc();

        return logs.stream()
                .map(l -> new AuditLogResponse(
                        l.getId(), l.getUsuarioId(), l.getEntidade(), l.getEntidadeId(),
                        l.getAcao(), l.getDadosAntes(), l.getDadosDepois(), l.getIpCriacao(), l.getCriadoEm()))
                .toList();
    }
}
