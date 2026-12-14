package com.projetoadvogado.iam.controller;

import com.projetoadvogado.iam.dto.IamDtos.GrupoRequest;
import com.projetoadvogado.iam.dto.IamDtos.GrupoResponse;
import com.projetoadvogado.iam.dto.IamDtos.PermissaoResponse;
import com.projetoadvogado.iam.service.GrupoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Grupos & Permissoes", description = "Gerenciamento de grupos de acesso (RBAC) e catalogo de permissoes")
public class GrupoController {

    private final GrupoService grupoService;

    public GrupoController(GrupoService grupoService) {
        this.grupoService = grupoService;
    }

    @GetMapping("/permissoes")
    @PreAuthorize("hasAuthority('GRUPO:LER')")
    @Operation(summary = "Listar catalogo global de permissoes")
    public List<PermissaoResponse> listarPermissoes() {
        return grupoService.listarCatalogoPermissoes();
    }

    @GetMapping("/grupos")
    @PreAuthorize("hasAuthority('GRUPO:LER')")
    @Operation(summary = "Listar grupos do escritorio atual")
    public List<GrupoResponse> listarGrupos() {
        return grupoService.listarGrupos();
    }

    @GetMapping("/grupos/{id}")
    @PreAuthorize("hasAuthority('GRUPO:LER')")
    @Operation(summary = "Buscar grupo por ID")
    public GrupoResponse buscarPorId(@PathVariable UUID id) {
        return grupoService.buscarPorId(id);
    }

    @PostMapping("/grupos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('GRUPO:GERENCIAR')")
    @Operation(summary = "Criar novo grupo com permissoes")
    public GrupoResponse criar(@Valid @RequestBody GrupoRequest request) {
        return grupoService.criar(request);
    }

    @PutMapping("/grupos/{id}")
    @PreAuthorize("hasAuthority('GRUPO:GERENCIAR')")
    @Operation(summary = "Atualizar grupo e suas permissoes")
    public GrupoResponse atualizar(@PathVariable UUID id, @Valid @RequestBody GrupoRequest request) {
        return grupoService.atualizar(id, request);
    }

    @PatchMapping("/grupos/{id}/ativo")
    @PreAuthorize("hasAuthority('GRUPO:GERENCIAR')")
    @Operation(summary = "Ativar ou desativar grupo parcialmente (PATCH)")
    public GrupoResponse alterarAtivo(@PathVariable UUID id, @RequestParam boolean ativo) {
        return grupoService.alterarAtivo(id, ativo);
    }

    @DeleteMapping("/grupos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('GRUPO:GERENCIAR')")
    @Operation(summary = "Remover grupo customizado (soft delete)")
    public void remover(@PathVariable UUID id) {
        grupoService.remover(id);
    }
}
