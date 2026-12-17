package com.projetoadvogado.iam.controller;

import com.projetoadvogado.iam.dto.AuthDtos.EncerrarEscritorioRequest;
import com.projetoadvogado.iam.service.PrivacidadeLgpdService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/escritorio")
@Tag(name = "Escritorio & Governanca", description = "Encerramento seguro do escritorio (cancelamento SaaS / LGPD)")
public class EscritorioController {

    private final PrivacidadeLgpdService privacidadeService;

    public EscritorioController(PrivacidadeLgpdService privacidadeService) {
        this.privacidadeService = privacidadeService;
    }

    @PostMapping("/encerrar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Encerrar o escritorio completo (exclusivo Socio Administrador, exige senha + CNPJ)")
    public void encerrarEscritorio(@Valid @RequestBody EncerrarEscritorioRequest request) {
        privacidadeService.encerrarEscritorio(request);
    }
}
