package com.projetoadvogado.rh.controller;

import com.projetoadvogado.rh.domain.FuncionarioOcorrenciaRh;
import com.projetoadvogado.rh.dto.RhAvancadoDtos.*;
import com.projetoadvogado.rh.service.RhAvancadoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/rh")
@Tag(name = "RH - Avancado & Folha", description = "Historico salarial, ocorrencias (ferias/bonus) e integracao Folha -> Contas a Pagar")
public class RhAvancadoController {

    private final RhAvancadoService service;

    public RhAvancadoController(RhAvancadoService service) {
        this.service = service;
    }

    @GetMapping("/funcionarios/{id}/historico-remuneracao")
    @PreAuthorize("hasAuthority('RH:VER_REMUNERACAO')")
    @Operation(summary = "Listar historico de reajustes salariais do funcionario")
    public List<HistoricoRemuneracaoResponse> listarHistorico(@PathVariable UUID id) {
        return service.listarHistoricoRemuneracao(id);
    }

    @PostMapping("/funcionarios/{id}/reajustes")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('FUNCIONARIO:EDITAR') and hasAuthority('RH:VER_REMUNERACAO')")
    @Operation(summary = "Registrar reajuste salarial (atualiza salario atual e grava trilha de auditoria)")
    public HistoricoRemuneracaoResponse registrarReajuste(
            @PathVariable UUID id,
            @Valid @RequestBody ReajusteSalarialRequest request
    ) {
        return service.registrarReajuste(id, request);
    }

    @GetMapping("/funcionarios/{id}/ocorrencias")
    @PreAuthorize("hasAuthority('FUNCIONARIO:LER')")
    @Operation(summary = "Listar ocorrencias de RH do funcionario (ferias, atestados, bonus)")
    public List<OcorrenciaRhResponse> listarOcorrencias(@PathVariable UUID id) {
        return service.listarOcorrencias(id);
    }

    @PostMapping("/funcionarios/{id}/ocorrencias")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('FUNCIONARIO:EDITAR')")
    @Operation(summary = "Registrar ocorrencia de RH (FERIAS, ATESTADO, AFASTAMENTO, ADVERTENCIA, BONUS)")
    public OcorrenciaRhResponse criarOcorrencia(
            @PathVariable UUID id,
            @Valid @RequestBody OcorrenciaRhRequest request
    ) {
        return service.criarOcorrencia(id, request);
    }

    @PatchMapping("/ocorrencias/{ocorrenciaId}/status")
    @PreAuthorize("hasAuthority('FUNCIONARIO:EDITAR')")
    @Operation(summary = "Atualizar status da ocorrencia (APROVADA, CONCLUIDA, CANCELADA)")
    public OcorrenciaRhResponse atualizarStatusOcorrencia(
            @PathVariable UUID ocorrenciaId,
            @RequestParam FuncionarioOcorrenciaRh.Status status
    ) {
        return service.atualizarStatusOcorrencia(ocorrenciaId, status);
    }

    @PostMapping("/folha/gerar-contas-pagar")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('CONTAS_PAGAR:LANCAR') and hasAuthority('RH:VER_REMUNERACAO')")
    @Operation(summary = "Fechar folha mensal gerando automaticamente Contas a Pagar (CLT e PJ + bonus)")
    public GerarFolhaResponse gerarFolha(@Valid @RequestBody GerarFolhaRequest request) {
        return service.gerarContasPagarFolha(request);
    }
}
