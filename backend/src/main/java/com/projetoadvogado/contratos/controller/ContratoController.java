package com.projetoadvogado.contratos.controller;

import com.projetoadvogado.contratos.domain.Contrato;
import com.projetoadvogado.contratos.dto.ContratoDtos.ContratoRequest;
import com.projetoadvogado.contratos.dto.ContratoDtos.ContratoResponse;
import com.projetoadvogado.contratos.dto.ContratoDtos.GerarParcelasRequest;
import com.projetoadvogado.contratos.dto.ContratoDtos.ParcelaResponse;
import com.projetoadvogado.contratos.service.ContratoService;
import com.projetoadvogado.shared.storage.RespostaArquivoUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/contratos")
@Tag(name = "Contratos", description = "Gestao de contratos de honorarios, terceiros e parcelas")
public class ContratoController {

    private final ContratoService contratoService;

    public ContratoController(ContratoService contratoService) {
        this.contratoService = contratoService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('CONTRATO:LER')")
    @Operation(summary = "Listar contratos do escritorio (filtro opcional por clienteId)")
    public List<ContratoResponse> listar(@RequestParam(required = false) UUID clienteId) {
        return contratoService.listar(clienteId);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('CONTRATO:LER')")
    @Operation(summary = "Buscar contrato por ID (incluindo parcelas)")
    public ContratoResponse buscarPorId(@PathVariable UUID id) {
        return contratoService.buscarPorId(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('CONTRATO:GERENCIAR')")
    @Operation(summary = "Criar novo contrato")
    public ContratoResponse criar(@Valid @RequestBody ContratoRequest request) {
        return contratoService.criar(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('CONTRATO:GERENCIAR')")
    @Operation(summary = "Atualizar contrato")
    public ContratoResponse atualizar(@PathVariable UUID id, @Valid @RequestBody ContratoRequest request) {
        return contratoService.atualizar(id, request);
    }

    @PostMapping("/{id}/parcelas/gerar")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('CONTRATO:GERENCIAR')")
    @Operation(summary = "Gerar N parcelas mensais automaticamente a partir do valor total do contrato")
    public List<ParcelaResponse> gerarParcelas(
            @PathVariable UUID id,
            @Valid @RequestBody GerarParcelasRequest request
    ) {
        return contratoService.gerarParcelas(id, request);
    }

    @GetMapping("/{id}/parcelas")
    @PreAuthorize("hasAuthority('CONTRATO:LER')")
    @Operation(summary = "Listar parcelas de um contrato")
    public List<ParcelaResponse> listarParcelas(@PathVariable UUID id) {
        return contratoService.listarParcelas(id);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('CONTRATO:GERENCIAR')")
    @Operation(summary = "Alterar apenas o status do contrato (PATCH)")
    public ContratoResponse alterarStatus(@PathVariable UUID id, @RequestParam Contrato.Status status) {
        return contratoService.alterarStatus(id, status);
    }

    @PostMapping(value = "/{id}/documento/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('CONTRATO:GERENCIAR')")
    @Operation(summary = "Fazer upload real do PDF assinado do contrato")
    public ContratoResponse uploadDocumento(@PathVariable UUID id, @RequestPart("arquivo") MultipartFile arquivo) {
        return contratoService.uploadDocumento(id, arquivo);
    }

    @GetMapping("/{id}/documento/download")
    @PreAuthorize("hasAuthority('CONTRATO:LER')")
    @Operation(summary = "Fazer download do documento anexado ao contrato")
    public ResponseEntity<byte[]> baixarDocumento(@PathVariable UUID id) {
        return RespostaArquivoUtil.montarDownload(contratoService.baixarDocumento(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('CONTRATO:GERENCIAR')")
    @Operation(summary = "Cancelar e remover contrato (soft delete)")
    public void remover(@PathVariable UUID id) {
        contratoService.remover(id);
    }
}
