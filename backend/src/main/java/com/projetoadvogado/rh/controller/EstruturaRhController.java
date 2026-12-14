package com.projetoadvogado.rh.controller;

import com.projetoadvogado.rh.dto.RhDtos.*;
import com.projetoadvogado.rh.service.EstruturaRhService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/rh")
@Tag(name = "RH - Estrutura", description = "Tipos de vinculo (CLT, Terceiro PJ, Socio...), departamentos e cargos")
public class EstruturaRhController {

    private final EstruturaRhService estruturaRhService;

    public EstruturaRhController(EstruturaRhService estruturaRhService) {
        this.estruturaRhService = estruturaRhService;
    }

    @GetMapping("/tipos-vinculo")
    @PreAuthorize("hasAuthority('FUNCIONARIO:LER')")
    @Operation(summary = "Listar tipos de vinculo do escritorio")
    public List<TipoVinculoResponse> listarTiposVinculo() {
        return estruturaRhService.listarTiposVinculo();
    }

    @PostMapping("/tipos-vinculo")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('RH:GERENCIAR_ESTRUTURA')")
    @Operation(summary = "Criar novo tipo de vinculo")
    public TipoVinculoResponse criarTipoVinculo(@Valid @RequestBody TipoVinculoRequest request) {
        return estruturaRhService.criarTipoVinculo(request);
    }

    @GetMapping("/departamentos")
    @PreAuthorize("hasAuthority('FUNCIONARIO:LER')")
    @Operation(summary = "Listar departamentos do escritorio")
    public List<DepartamentoResponse> listarDepartamentos() {
        return estruturaRhService.listarDepartamentos();
    }

    @PostMapping("/departamentos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('RH:GERENCIAR_ESTRUTURA')")
    @Operation(summary = "Criar novo departamento")
    public DepartamentoResponse criarDepartamento(@Valid @RequestBody DepartamentoRequest request) {
        return estruturaRhService.criarDepartamento(request);
    }

    @GetMapping("/cargos")
    @PreAuthorize("hasAuthority('FUNCIONARIO:LER')")
    @Operation(summary = "Listar cargos do escritorio")
    public List<CargoResponse> listarCargos() {
        return estruturaRhService.listarCargos();
    }

    @PostMapping("/cargos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('RH:GERENCIAR_ESTRUTURA')")
    @Operation(summary = "Criar novo cargo")
    public CargoResponse criarCargo(@Valid @RequestBody CargoRequest request) {
        return estruturaRhService.criarCargo(request);
    }
}
