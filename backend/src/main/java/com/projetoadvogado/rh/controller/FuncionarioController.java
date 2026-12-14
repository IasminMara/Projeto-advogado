package com.projetoadvogado.rh.controller;

import com.projetoadvogado.rh.domain.FuncionarioStatus;
import com.projetoadvogado.rh.dto.RhDtos.DesligamentoRequest;
import com.projetoadvogado.rh.dto.RhDtos.FuncionarioRequest;
import com.projetoadvogado.rh.dto.RhDtos.FuncionarioResponse;
import com.projetoadvogado.rh.service.FuncionarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/rh/funcionarios")
@Tag(name = "RH - Funcionarios", description = "Cadastro e gestao de funcionarios (CLT, PJ, Socios, Estagiarios)")
public class FuncionarioController {

    private final FuncionarioService funcionarioService;

    public FuncionarioController(FuncionarioService funcionarioService) {
        this.funcionarioService = funcionarioService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('FUNCIONARIO:LER')")
    @Operation(summary = "Listar funcionarios do escritorio (com filtros opcionais por status ou tipo de vinculo)")
    public List<FuncionarioResponse> listar(
            @RequestParam(required = false) FuncionarioStatus status,
            @RequestParam(required = false) UUID tipoVinculoId
    ) {
        return funcionarioService.listar(status, tipoVinculoId);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('FUNCIONARIO:LER')")
    @Operation(summary = "Buscar funcionario por ID")
    public FuncionarioResponse buscarPorId(@PathVariable UUID id) {
        return funcionarioService.buscarPorId(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('FUNCIONARIO:CRIAR')")
    @Operation(summary = "Cadastrar novo funcionario")
    public FuncionarioResponse criar(@Valid @RequestBody FuncionarioRequest request) {
        return funcionarioService.criar(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('FUNCIONARIO:EDITAR')")
    @Operation(summary = "Atualizar dados do funcionario")
    public FuncionarioResponse atualizar(@PathVariable UUID id, @Valid @RequestBody FuncionarioRequest request) {
        return funcionarioService.atualizar(id, request);
    }

    @PostMapping("/{id}/desligar")
    @PreAuthorize("hasAuthority('FUNCIONARIO:DESLIGAR')")
    @Operation(summary = "Registrar desligamento do funcionario")
    public FuncionarioResponse desligar(@PathVariable UUID id, @Valid @RequestBody DesligamentoRequest request) {
        return funcionarioService.desligar(id, request);
    }
}
