package com.projetoadvogado.clientes.controller;

import com.projetoadvogado.clientes.domain.Cliente;
import com.projetoadvogado.clientes.dto.ClienteDtos.AcessoPortalResponse;
import com.projetoadvogado.clientes.dto.ClienteDtos.ClienteRequest;
import com.projetoadvogado.clientes.dto.ClienteDtos.ClienteResponse;
import com.projetoadvogado.clientes.dto.ClienteDtos.ContatoRequest;
import com.projetoadvogado.clientes.dto.ClienteDtos.ContatoResponse;
import com.projetoadvogado.clientes.dto.ClienteDtos.LiberarAcessoPortalRequest;
import com.projetoadvogado.clientes.service.ClientePortalAcessoService;
import com.projetoadvogado.clientes.service.ClienteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/clientes")
@Tag(name = "Clientes", description = "Cadastro de clientes PF e PJ do escritorio")
public class ClienteController {

    private final ClienteService clienteService;
    private final ClientePortalAcessoService portalAcessoService;

    public ClienteController(ClienteService clienteService, ClientePortalAcessoService portalAcessoService) {
        this.clienteService = clienteService;
        this.portalAcessoService = portalAcessoService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('CLIENTE:LER')")
    @Operation(summary = "Listar clientes do escritorio")
    public List<ClienteResponse> listar(@RequestParam(required = false) Cliente.Status status) {
        return clienteService.listar(status);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('CLIENTE:LER')")
    @Operation(summary = "Buscar cliente por ID")
    public ClienteResponse buscarPorId(@PathVariable UUID id) {
        return clienteService.buscarPorId(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('CLIENTE:GERENCIAR')")
    @Operation(summary = "Cadastrar novo cliente (PF ou PJ)")
    public ClienteResponse criar(@Valid @RequestBody ClienteRequest request) {
        return clienteService.criar(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('CLIENTE:GERENCIAR')")
    @Operation(summary = "Atualizar dados do cliente")
    public ClienteResponse atualizar(@PathVariable UUID id, @Valid @RequestBody ClienteRequest request) {
        return clienteService.atualizar(id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('CLIENTE:GERENCIAR')")
    @Operation(summary = "Alterar apenas o status do cliente (PATCH)")
    public ClienteResponse alterarStatus(@PathVariable UUID id, @RequestParam Cliente.Status status) {
        return clienteService.alterarStatus(id, status);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('CLIENTE:GERENCIAR')")
    @Operation(summary = "Inativar/remover cliente (soft delete)")
    public void remover(@PathVariable UUID id) {
        clienteService.remover(id);
    }

    @GetMapping("/{id}/contatos")
    @PreAuthorize("hasAuthority('CLIENTE:LER')")
    @Operation(summary = "Listar contatos vinculados ao cliente (ex.: socio, financeiro, juridico)")
    public List<ContatoResponse> listarContatos(@PathVariable UUID id) {
        return clienteService.listarContatos(id);
    }

    @PostMapping("/{id}/contatos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('CLIENTE:GERENCIAR')")
    @Operation(summary = "Adicionar contato ao cliente")
    public ContatoResponse adicionarContato(@PathVariable UUID id, @Valid @RequestBody ContatoRequest request) {
        return clienteService.adicionarContato(id, request);
    }

    @PutMapping("/{id}/contatos/{contatoId}")
    @PreAuthorize("hasAuthority('CLIENTE:GERENCIAR')")
    @Operation(summary = "Atualizar contato do cliente")
    public ContatoResponse atualizarContato(
            @PathVariable UUID id,
            @PathVariable UUID contatoId,
            @Valid @RequestBody ContatoRequest request
    ) {
        return clienteService.atualizarContato(id, contatoId, request);
    }

    @DeleteMapping("/{id}/contatos/{contatoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('CLIENTE:GERENCIAR')")
    @Operation(summary = "Remover contato do cliente (soft delete)")
    public void removerContato(@PathVariable UUID id, @PathVariable UUID contatoId) {
        clienteService.removerContato(id, contatoId);
    }

    @GetMapping("/{id}/acesso-portal")
    @PreAuthorize("hasAuthority('CLIENTE:LER')")
    @Operation(summary = "Consultar status do acesso do cliente ao Portal do Cliente")
    public AcessoPortalResponse consultarAcessoPortal(@PathVariable UUID id) {
        return portalAcessoService.consultarAcesso(id);
    }

    @PostMapping("/{id}/acesso-portal")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('CLIENTE:GERENCIAR')")
    @Operation(summary = "Liberar ou atualizar senha/e-mail de acesso do cliente ao Portal")
    public AcessoPortalResponse liberarAcessoPortal(
            @PathVariable UUID id,
            @Valid @RequestBody LiberarAcessoPortalRequest request
    ) {
        return portalAcessoService.liberarOuAtualizarAcesso(id, request);
    }

    @DeleteMapping("/{id}/acesso-portal")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('CLIENTE:GERENCIAR')")
    @Operation(summary = "Revogar (desativar) acesso do cliente ao Portal do Cliente")
    public void revogarAcessoPortal(@PathVariable UUID id) {
        portalAcessoService.revogarAcesso(id);
    }
}
