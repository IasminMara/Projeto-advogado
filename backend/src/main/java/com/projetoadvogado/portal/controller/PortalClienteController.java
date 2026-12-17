package com.projetoadvogado.portal.controller;

import com.projetoadvogado.portal.dto.PortalClienteDtos.ContratoPortal;
import com.projetoadvogado.portal.dto.PortalClienteDtos.ProcessoDetalhePortal;
import com.projetoadvogado.portal.dto.PortalClienteDtos.ProcessoResumoPortal;
import com.projetoadvogado.portal.service.PortalClienteService;
import com.projetoadvogado.relatorios.service.RelatorioPdfService;
import com.projetoadvogado.shared.storage.RespostaArquivoUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/portal-cliente")
@PreAuthorize("hasAuthority('PORTAL_CLIENTE:LER')")
@Tag(name = "Portal do Cliente", description = "Consulta isolada de processos, andamentos, documentos e contratos do proprio cliente")
public class PortalClienteController {

    private final PortalClienteService portalService;
    private final RelatorioPdfService pdfService;

    public PortalClienteController(PortalClienteService portalService, RelatorioPdfService pdfService) {
        this.portalService = portalService;
        this.pdfService = pdfService;
    }

    @GetMapping("/meus-processos")
    @Operation(summary = "Listar somente os processos vinculados ao cliente autenticado")
    public List<ProcessoResumoPortal> listarMeusProcessos() {
        return portalService.listarMeusProcessos();
    }

    @GetMapping("/meus-processos/{id}")
    @Operation(summary = "Detalhar processo do cliente (com andamentos, prazos e documentos visiveis)")
    public ProcessoDetalhePortal detalharMeuProcesso(@PathVariable UUID id) {
        return portalService.detalharMeuProcesso(id);
    }

    @GetMapping("/meus-processos/{id}/documentos/{documentoId}/download")
    @Operation(summary = "Baixar documento marcado como visivel ao cliente no processo")
    public ResponseEntity<byte[]> baixarDocumento(@PathVariable UUID id, @PathVariable UUID documentoId) {
        return RespostaArquivoUtil.montarDownload(portalService.baixarDocumentoDoMeuProcesso(id, documentoId));
    }

    @GetMapping("/meus-processos/{id}/pdf")
    @Operation(summary = "Baixar resumo atualizado do proprio processo em PDF (sem dados internos do escritorio)")
    public ResponseEntity<byte[]> baixarPdfMeuProcesso(@PathVariable UUID id) {
        return RespostaArquivoUtil.montarDownload(pdfService.gerarFichaProcessoPortalClientePdf(id));
    }

    @GetMapping("/meus-contratos")
    @Operation(summary = "Listar contratos e parcelas do cliente autenticado")
    public List<ContratoPortal> listarMeusContratos() {
        return portalService.listarMeusContratos();
    }
}
