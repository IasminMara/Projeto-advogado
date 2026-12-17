package com.projetoadvogado.processos.controller;

import com.projetoadvogado.processos.domain.Processo;
import com.projetoadvogado.processos.domain.ProcessoPrazo;
import com.projetoadvogado.processos.dto.ProcessoDtos.*;
import com.projetoadvogado.processos.service.ProcessoService;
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
@RequestMapping("/api/v1/processos")
@Tag(name = "Processos Juridicos", description = "Gestao de processos (CNJ), partes, andamentos e agenda de prazos/audiencias")
public class ProcessoController {

    private final ProcessoService service;

    public ProcessoController(ProcessoService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('PROCESSO:LER')")
    @Operation(summary = "Listar processos do escritorio (filtros opcionais por status ou clienteId)")
    public List<ProcessoResponse> listar(
            @RequestParam(required = false) Processo.Status status,
            @RequestParam(required = false) UUID clienteId
    ) {
        return service.listar(status, clienteId);
    }

    @GetMapping("/prazos")
    @PreAuthorize("hasAuthority('PROCESSO:LER')")
    @Operation(summary = "Listar agenda geral de prazos e audiencias do escritorio")
    public List<PrazoResponse> listarAgendaPrazos(@RequestParam(required = false) ProcessoPrazo.Status status) {
        return service.listarAgendaPrazos(status);
    }

    @PostMapping("/prazos/{prazoId}/concluir")
    @PreAuthorize("hasAuthority('PROCESSO:EDITAR')")
    @Operation(summary = "Marcar prazo ou audiencia como concluido")
    public PrazoResponse concluirPrazo(@PathVariable UUID prazoId) {
        return service.concluirPrazo(prazoId);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('PROCESSO:LER')")
    @Operation(summary = "Buscar processo por ID (com partes, andamentos e prazos)")
    public ProcessoResponse buscarPorId(@PathVariable UUID id) {
        return service.buscarPorId(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PROCESSO:CRIAR')")
    @Operation(summary = "Cadastrar novo processo juridico")
    public ProcessoResponse criar(@Valid @RequestBody ProcessoRequest request) {
        return service.criar(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('PROCESSO:EDITAR')")
    @Operation(summary = "Atualizar dados do processo")
    public ProcessoResponse atualizar(@PathVariable UUID id, @Valid @RequestBody ProcessoRequest request) {
        return service.atualizar(id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('PROCESSO:EDITAR')")
    @Operation(summary = "Atualizar apenas status e/ou fase atual do processo (PATCH)")
    public ProcessoResponse alterarStatus(
            @PathVariable UUID id,
            @RequestParam Processo.Status status,
            @RequestParam(required = false) String faseAtual
    ) {
        return service.alterarStatus(id, status, faseAtual);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('PROCESSO:EXCLUIR')")
    @Operation(summary = "Arquivar processo (soft delete)")
    public void arquivar(@PathVariable UUID id) {
        service.arquivar(id);
    }

    @GetMapping("/{id}/partes")
    @PreAuthorize("hasAuthority('PROCESSO:LER')")
    @Operation(summary = "Listar partes envolvidas no processo")
    public List<ParteResponse> listarPartes(@PathVariable UUID id) {
        return service.listarPartes(id);
    }

    @PostMapping("/{id}/partes")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PROCESSO:EDITAR')")
    @Operation(summary = "Adicionar parte ao processo (Autor, Reu, Testemunha, etc.)")
    public ParteResponse adicionarParte(@PathVariable UUID id, @Valid @RequestBody ParteRequest request) {
        return service.adicionarParte(id, request);
    }

    @GetMapping("/{id}/andamentos")
    @PreAuthorize("hasAuthority('PROCESSO:LER')")
    @Operation(summary = "Listar historico de andamentos do processo")
    public List<AndamentoResponse> listarAndamentos(@PathVariable UUID id) {
        return service.listarAndamentos(id);
    }

    @PostMapping("/{id}/andamentos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PROCESSO:EDITAR')")
    @Operation(summary = "Registrar novo andamento processual")
    public AndamentoResponse registrarAndamento(@PathVariable UUID id, @Valid @RequestBody AndamentoRequest request) {
        return service.registrarAndamento(id, request);
    }

    @GetMapping("/{id}/prazos")
    @PreAuthorize("hasAuthority('PROCESSO:LER')")
    @Operation(summary = "Listar prazos e audiencias de um processo")
    public List<PrazoResponse> listarPrazos(@PathVariable UUID id) {
        return service.listarPrazosDoProcesso(id);
    }

    @PostMapping("/{id}/prazos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PROCESSO:EDITAR')")
    @Operation(summary = "Agendar prazo fatal, audiencia ou protocolo no processo")
    public PrazoResponse criarPrazo(@PathVariable UUID id, @Valid @RequestBody PrazoRequest request) {
        return service.criarPrazo(id, request);
    }

    @GetMapping("/{id}/responsaveis")
    @PreAuthorize("hasAuthority('PROCESSO:LER')")
    @Operation(summary = "Listar equipe de advogados/estagiarios vinculados ao processo")
    public List<ResponsavelResponse> listarResponsaveis(@PathVariable UUID id) {
        return service.listarResponsaveis(id);
    }

    @PostMapping("/{id}/responsaveis")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PROCESSO:EDITAR')")
    @Operation(summary = "Adicionar advogado/estagiario na equipe do processo")
    public ResponsavelResponse adicionarResponsavel(@PathVariable UUID id, @Valid @RequestBody ResponsavelRequest request) {
        return service.adicionarResponsavel(id, request);
    }

    @DeleteMapping("/{id}/responsaveis/{responsavelId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('PROCESSO:EDITAR')")
    @Operation(summary = "Remover membro da equipe do processo (soft delete)")
    public void removerResponsavel(@PathVariable UUID id, @PathVariable UUID responsavelId) {
        service.removerResponsavel(id, responsavelId);
    }

    @GetMapping("/{id}/documentos")
    @PreAuthorize("hasAuthority('PROCESSO:LER')")
    @Operation(summary = "Listar documentos e pecas anexados ao processo")
    public List<DocumentoResponse> listarDocumentos(@PathVariable UUID id) {
        return service.listarDocumentos(id);
    }

    @PostMapping("/{id}/documentos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PROCESSO:EDITAR')")
    @Operation(summary = "Registrar documento ou peca processual")
    public DocumentoResponse anexarDocumento(@PathVariable UUID id, @Valid @RequestBody DocumentoRequest request) {
        return service.anexarDocumento(id, request);
    }

    @PostMapping(value = "/{id}/documentos/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PROCESSO:EDITAR')")
    @Operation(summary = "Fazer upload real de PDF/imagem e anexar ao processo")
    public DocumentoResponse uploadDocumento(
            @PathVariable UUID id,
            @RequestPart("arquivo") MultipartFile arquivo,
            @RequestParam(defaultValue = "PECA_PROCESSUAL") String tipoPeca,
            @RequestParam(required = false) UUID andamentoId,
            @RequestParam(defaultValue = "true") boolean visivelCliente
    ) {
        return service.uploadDocumento(id, arquivo, tipoPeca, andamentoId, visivelCliente);
    }

    @GetMapping("/{id}/documentos/{documentoId}/download")
    @PreAuthorize("hasAuthority('PROCESSO:LER')")
    @Operation(summary = "Fazer download do arquivo anexado ao processo")
    public ResponseEntity<byte[]> baixarDocumento(@PathVariable UUID id, @PathVariable UUID documentoId) {
        return RespostaArquivoUtil.montarDownload(service.baixarDocumento(id, documentoId));
    }

    @DeleteMapping("/{id}/documentos/{documentoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('PROCESSO:EDITAR')")
    @Operation(summary = "Remover documento do processo (soft delete)")
    public void removerDocumento(@PathVariable UUID id, @PathVariable UUID documentoId) {
        service.removerDocumento(id, documentoId);
    }
}
