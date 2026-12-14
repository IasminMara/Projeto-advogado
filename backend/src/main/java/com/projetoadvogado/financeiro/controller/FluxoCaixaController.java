package com.projetoadvogado.financeiro.controller;

import com.projetoadvogado.financeiro.dto.FinanceiroDtos.FluxoCaixaResumoResponse;
import com.projetoadvogado.financeiro.dto.FinanceiroDtos.MovimentacaoResponse;
import com.projetoadvogado.financeiro.service.FluxoCaixaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/financeiro")
@Tag(name = "Financeiro - Fluxo de Caixa", description = "Extrato de movimentacoes e fluxo de caixa realizado + projetado")
public class FluxoCaixaController {

    private final FluxoCaixaService service;

    public FluxoCaixaController(FluxoCaixaService service) {
        this.service = service;
    }

    @GetMapping("/movimentacoes")
    @PreAuthorize("hasAuthority('FLUXO_CAIXA:LER')")
    @Operation(summary = "Listar movimentacoes bancarias realizadas no periodo")
    public List<MovimentacaoResponse> listarMovimentacoes(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim
    ) {
        return service.listarMovimentacoes(inicio, fim);
    }

    @GetMapping("/fluxo-caixa")
    @PreAuthorize("hasAuthority('FLUXO_CAIXA:LER')")
    @Operation(summary = "Consultar resumo e linha do tempo do Fluxo de Caixa (Realizado + Projetado)")
    public FluxoCaixaResumoResponse obterFluxoCaixa(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim
    ) {
        return service.obterFluxoCaixa(inicio, fim);
    }
}
