package com.projetoadvogado.relatorios.controller;

import com.projetoadvogado.relatorios.dto.RelatorioDtos.DashboardGerencialResponse;
import com.projetoadvogado.relatorios.service.DashboardGerencialService;
import com.projetoadvogado.relatorios.service.RelatorioPdfService;
import com.projetoadvogado.shared.storage.RespostaArquivoUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/relatorios")
@Tag(name = "Relatorios & Dashboard", description = "KPIs gerenciais para graficos e exportacao de relatorios em PDF")
public class RelatorioController {

    private final DashboardGerencialService dashboardService;
    private final RelatorioPdfService pdfService;

    public RelatorioController(DashboardGerencialService dashboardService, RelatorioPdfService pdfService) {
        this.dashboardService = dashboardService;
        this.pdfService = pdfService;
    }

    @GetMapping("/dashboard")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Obter KPIs consolidados, processos por area/status e evolucao financeira dos ultimos 6 meses")
    public DashboardGerencialResponse dashboard() {
        return dashboardService.obterDashboard();
    }

    @GetMapping("/processos/{id}/pdf")
    @PreAuthorize("hasAuthority('PROCESSO:LER')")
    @Operation(summary = "Exportar Ficha Completa do Processo em PDF")
    public ResponseEntity<byte[]> exportarFichaProcesso(@PathVariable UUID id) {
        return RespostaArquivoUtil.montarDownload(pdfService.gerarFichaProcessoPdf(id));
    }

    @GetMapping("/financeiro/fluxo-caixa/pdf")
    @PreAuthorize("hasAuthority('FLUXO_CAIXA:LER')")
    @Operation(summary = "Exportar Demonstrativo de Fluxo de Caixa em PDF")
    public ResponseEntity<byte[]> exportarFluxoCaixa(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim
    ) {
        return RespostaArquivoUtil.montarDownload(pdfService.gerarFluxoCaixaPdf(dataInicio, dataFim));
    }
}
