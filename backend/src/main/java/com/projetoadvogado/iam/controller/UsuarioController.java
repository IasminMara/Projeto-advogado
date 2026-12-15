package com.projetoadvogado.iam.controller;

import com.projetoadvogado.iam.dto.IamDtos.PermissaoOverrideRequest;
import com.projetoadvogado.iam.dto.IamDtos.UsuarioCreateRequest;
import com.projetoadvogado.iam.dto.IamDtos.UsuarioResponse;
import com.projetoadvogado.iam.dto.IamDtos.UsuarioUpdateRequest;
import com.projetoadvogado.iam.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/usuarios")
@Tag(name = "Usuarios", description = "Cadastro de usuarios do escritorio, grupos e excecoes de permissao")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('USUARIO:LER')")
    @Operation(summary = "Listar usuarios do escritorio")
    public List<UsuarioResponse> listar() {
        return usuarioService.listar();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('USUARIO:LER')")
    @Operation(summary = "Buscar usuario por ID")
    public UsuarioResponse buscarPorId(@PathVariable UUID id) {
        return usuarioService.buscarPorId(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('USUARIO:CRIAR')")
    @Operation(summary = "Criar usuario no escritorio")
    public UsuarioResponse criar(@Valid @RequestBody UsuarioCreateRequest request) {
        return usuarioService.criar(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('USUARIO:EDITAR')")
    @Operation(summary = "Atualizar dados, status ou grupos do usuario")
    public UsuarioResponse atualizar(@PathVariable UUID id, @Valid @RequestBody UsuarioUpdateRequest request) {
        return usuarioService.atualizar(id, request);
    }

    @PostMapping("/{id}/permissoes-override")
    @PreAuthorize("hasAuthority('USUARIO:EDITAR')")
    @Operation(summary = "Conceder (PERMITIR) ou revogar (NEGAR) uma permissao especifica para o usuario")
    public UsuarioResponse definirOverride(
            @PathVariable UUID id,
            @Valid @RequestBody PermissaoOverrideRequest request
    ) {
        return usuarioService.definirPermissaoOverride(id, request);
    }

    @PatchMapping("/{id}/ativo")
    @PreAuthorize("hasAuthority('USUARIO:DESATIVAR')")
    @Operation(summary = "Ativar ou desativar usuario parcialmente (PATCH)")
    public UsuarioResponse alterarAtivo(@PathVariable UUID id, @RequestParam boolean ativo) {
        return usuarioService.alterarAtivo(id, ativo);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('USUARIO:DESATIVAR')")
    @Operation(summary = "Remover usuario do escritorio (soft delete)")
    public void remover(@PathVariable UUID id) {
        usuarioService.remover(id);
    }
}
