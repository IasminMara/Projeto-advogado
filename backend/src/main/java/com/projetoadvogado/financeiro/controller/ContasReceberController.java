package com.projetoadvogado.financeiro.controller;

import com.projetoadvogado.financeiro.domain.ContaReceber;
import com.projetoadvogado.financeiro.dto.FinanceiroDtos.BaixaContaReceberRequest;
import com.projetoadvogado.financeiro.dto.FinanceiroDtos.ContaReceberRequest;
import com.projetoadvogado.financeiro.dto.FinanceiroDtos.ContaReceberResponse;
import com.projetoadvogado.financeiro.service.ContasReceberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/financeiro/contas-receber")
@Tag(name = "Financeiro - Contas a Receber", description = "Honorarios, cobrancas e recebimentos para compor o fluxo de caixa")
public class ContasReceberController {

    private final ContasReceberService service;

    public ContasReceberController(ContasReceberService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('FLUXO_CAIXA:LER')")
    @Operation(summary = "Listar contas a receber (filtro opcional por status)")
    public List<ContaReceberResponse> listar(@RequestParam(required = false) ContaReceber.Status status) {
        return service.listar(status);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('FLUXO_CAIXA:LER')")
    @Operation(summary = "Buscar conta a receber por ID")
    public ContaReceberResponse buscarPorId(@PathVariable UUID id) {
        return service.buscarPorId(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('FLUXO_CAIXA:GERENCIAR')")
    @Operation(summary = "Lancar nova conta a receber")
    public ContaReceberResponse criar(@Valid @RequestBody ContaReceberRequest request) {
        return service.criar(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('FLUXO_CAIXA:GERENCIAR')")
    @Operation(summary = "Atualizar conta a receber em aberto")
    public ContaReceberResponse atualizar(@PathVariable UUID id, @Valid @RequestBody ContaReceberRequest request) {
        return service.atualizar(id, request);
    }

    @PostMapping("/{id}/receber")
    @PreAuthorize("hasAuthority('FLUXO_CAIXA:GERENCIAR')")
    @Operation(summary = "Registrar recebimento — credita conta bancaria e lanca ENTRADA no fluxo de caixa")
    public ContaReceberResponse receber(@PathVariable UUID id, @Valid @RequestBody BaixaContaReceberRequest request) {
        return service.receber(id, request);
    }

    @PatchMapping("/{id}/cancelar")
    @PreAuthorize("hasAuthority('FLUXO_CAIXA:GERENCIAR')")
    @Operation(summary = "Cancelar conta a receber em aberto (PATCH)")
    public ContaReceberResponse cancelar(@PathVariable UUID id) {
        return service.cancelar(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('FLUXO_CAIXA:GERENCIAR')")
    @Operation(summary = "Remover conta a receber em aberto (soft delete)")
    public void remover(@PathVariable UUID id) {
        service.remover(id);
    }
}
