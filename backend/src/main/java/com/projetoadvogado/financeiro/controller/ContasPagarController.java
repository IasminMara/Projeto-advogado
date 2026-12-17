package com.projetoadvogado.financeiro.controller;

import com.projetoadvogado.financeiro.domain.ContaPagar;
import com.projetoadvogado.financeiro.dto.FinanceiroDtos.BaixaContaPagarRequest;
import com.projetoadvogado.financeiro.dto.FinanceiroDtos.ContaPagarRequest;
import com.projetoadvogado.financeiro.dto.FinanceiroDtos.ContaPagarResponse;
import com.projetoadvogado.financeiro.service.ContasPagarService;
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

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('CONTAS_PAGAR:LANCAR')")
    @Operation(summary = "Atualizar conta a pagar em aberto")
    public ContaPagarResponse atualizar(@PathVariable UUID id, @Valid @RequestBody ContaPagarRequest request) {
        return service.atualizar(id, request);
    }

    @PostMapping("/{id}/baixar")
    @PreAuthorize("hasAuthority('CONTAS_PAGAR:BAIXAR')")
    @Operation(summary = "Registrar pagamento (baixa) — debita conta bancaria e lanca SAIDA no fluxo de caixa")
    public ContaPagarResponse baixar(@PathVariable UUID id, @Valid @RequestBody BaixaContaPagarRequest request) {
        return service.baixar(id, request);
    }

    @RequestMapping(value = "/{id}/cancelar", method = {RequestMethod.POST, RequestMethod.PATCH})
    @PreAuthorize("hasAuthority('CONTAS_PAGAR:LANCAR')")
    @Operation(summary = "Cancelar conta a pagar em aberto (PATCH/POST)")
    public ContaPagarResponse cancelar(@PathVariable UUID id) {
        return service.cancelar(id);
    }

    @PostMapping(value = "/{id}/comprovante/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('CONTAS_PAGAR:LANCAR')")
    @Operation(summary = "Fazer upload real de boleto ou comprovante de pagamento")
    public ContaPagarResponse uploadComprovante(@PathVariable UUID id, @RequestPart("arquivo") MultipartFile arquivo) {
        return service.uploadComprovante(id, arquivo);
    }

    @GetMapping("/{id}/comprovante/download")
    @PreAuthorize("hasAuthority('CONTAS_PAGAR:LER')")
    @Operation(summary = "Fazer download do comprovante anexado a conta a pagar")
    public ResponseEntity<byte[]> baixarComprovante(@PathVariable UUID id) {
        return RespostaArquivoUtil.montarDownload(service.baixarComprovante(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('CONTAS_PAGAR:LANCAR')")
    @Operation(summary = "Remover conta a pagar em aberto (soft delete)")
    public void remover(@PathVariable UUID id) {
        service.remover(id);
    }
}
