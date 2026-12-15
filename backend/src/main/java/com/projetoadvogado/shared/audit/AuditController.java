package com.projetoadvogado.shared.audit;

import com.projetoadvogado.shared.audit.AuditService.AuditLogResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/auditoria")
@Tag(name = "Auditoria (LGPD)", description = "Trilha de auditoria de operacoes sensiveis do escritorio")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('AUDITORIA:LER')")
    @Operation(summary = "Listar ultimos 100 registros de auditoria (filtro opcional por entidade)")
    public List<AuditLogResponse> listar(@RequestParam(required = false) String entidade) {
        return auditService.listar(entidade);
    }
}
