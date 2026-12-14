package com.projetoadvogado.financeiro.controller;

import com.projetoadvogado.financeiro.domain.ContaPagar;
import com.projetoadvogado.financeiro.dto.FinanceiroDtos.BaixaContaPagarRequest;
import com.projetoadvogado.financeiro.dto.FinanceiroDtos.ContaPagarRequest;
import com.projetoadvogado.financeiro.dto.FinanceiroDtos.ContaPagarResponse;
import com.projetoadvogado.financeiro.service.ContasPagarService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/financeiro/contas-pagar")
@Tag(name = "Financeiro - Contas a Pagar", description = "Lancamento, baixa (pagamento) e controle de contas a pagar")
public class ContasPagarController {

    private final ContasPagarService service;

    public ContasPagarController(ContasPagarService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('CONTAS_PAGAR:LER')")
    @Operation(summary = "Listar contas a pagar (filtro opcional por status)")
    public List<ContaPagarResponse> listar(@RequestParam(required = false) ContaPagar.Status status) {
        return service.listar(status);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('CONTAS_PAGAR:LER')")
    @Operation(summary = "Buscar conta a pagar por ID")
    public ContaPagarResponse buscarPorId(@PathVariable UUID id) {
        return service.buscarPorId(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('CONTAS_PAGAR:LANCAR')")
    @Operation(summary = "Lancar nova conta a pagar")
    public ContaPagarResponse criar(@Valid @RequestBody ContaPagarRequest request) {
        return service.criar(request);
    }

    @PostMapping("/{id}/baixar")
    @PreAuthorize("hasAuthority('CONTAS_PAGAR:BAIXAR')")
    @Operation(summary = "Registrar pagamento (baixa) — debita conta bancaria e lanca SAIDA no fluxo de caixa")
    public ContaPagarResponse baixar(@PathVariable UUID id, @Valid @RequestBody BaixaContaPagarRequest request) {
        return service.baixar(id, request);
    }

    @PostMapping("/{id}/cancelar")
    @PreAuthorize("hasAuthority('CONTAS_PAGAR:LANCAR')")
    @Operation(summary = "Cancelar conta a pagar em aberto")
    public ContaPagarResponse cancelar(@PathVariable UUID id) {
        return service.cancelar(id);
    }
}
