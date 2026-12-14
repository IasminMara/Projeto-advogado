package com.projetoadvogado.financeiro.controller;

import com.projetoadvogado.financeiro.domain.CategoriaFinanceira;
import com.projetoadvogado.financeiro.dto.FinanceiroDtos.*;
import com.projetoadvogado.financeiro.service.EstruturaFinanceiraService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/financeiro")
@Tag(name = "Financeiro - Estrutura", description = "Fornecedores, contas bancarias, plano de contas e centros de custo")
public class EstruturaFinanceiraController {

    private final EstruturaFinanceiraService service;

    public EstruturaFinanceiraController(EstruturaFinanceiraService service) {
        this.service = service;
    }

    @GetMapping("/fornecedores")
    @PreAuthorize("hasAuthority('CONTAS_PAGAR:LER')")
    @Operation(summary = "Listar fornecedores do escritorio")
    public List<FornecedorResponse> listarFornecedores() {
        return service.listarFornecedores();
    }

    @PostMapping("/fornecedores")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('CONTAS_PAGAR:LANCAR')")
    @Operation(summary = "Cadastrar novo fornecedor")
    public FornecedorResponse criarFornecedor(@Valid @RequestBody FornecedorRequest request) {
        return service.criarFornecedor(request);
    }

    @GetMapping("/contas-bancarias")
    @PreAuthorize("hasAnyAuthority('FLUXO_CAIXA:LER', 'CONTAS_PAGAR:LER')")
    @Operation(summary = "Listar contas bancarias e seus saldos atuais")
    public List<ContaBancariaResponse> listarContasBancarias() {
        return service.listarContasBancarias();
    }

    @PostMapping("/contas-bancarias")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('FLUXO_CAIXA:GERENCIAR')")
    @Operation(summary = "Cadastrar nova conta bancaria ou caixa interno")
    public ContaBancariaResponse criarContaBancaria(@Valid @RequestBody ContaBancariaRequest request) {
        return service.criarContaBancaria(request);
    }

    @GetMapping("/categorias")
    @PreAuthorize("hasAnyAuthority('FLUXO_CAIXA:LER', 'CONTAS_PAGAR:LER')")
    @Operation(summary = "Listar plano de contas / categorias financeiras (filtro opcional por RECEITA ou DESPESA)")
    public List<CategoriaResponse> listarCategorias(@RequestParam(required = false) CategoriaFinanceira.Tipo tipo) {
        return service.listarCategorias(tipo);
    }

    @PostMapping("/categorias")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('FLUXO_CAIXA:GERENCIAR')")
    @Operation(summary = "Cadastrar nova categoria financeira")
    public CategoriaResponse criarCategoria(@Valid @RequestBody CategoriaRequest request) {
        return service.criarCategoria(request);
    }

    @GetMapping("/centros-custo")
    @PreAuthorize("hasAnyAuthority('FLUXO_CAIXA:LER', 'CONTAS_PAGAR:LER')")
    @Operation(summary = "Listar centros de custo")
    public List<CentroCustoResponse> listarCentrosCusto() {
        return service.listarCentrosCusto();
    }

    @PostMapping("/centros-custo")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('FLUXO_CAIXA:GERENCIAR')")
    @Operation(summary = "Cadastrar novo centro de custo")
    public CentroCustoResponse criarCentroCusto(@Valid @RequestBody CentroCustoRequest request) {
        return service.criarCentroCusto(request);
    }
}
