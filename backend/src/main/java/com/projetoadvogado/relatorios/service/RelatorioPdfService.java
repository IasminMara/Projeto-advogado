package com.projetoadvogado.relatorios.service;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.projetoadvogado.financeiro.dto.FinanceiroDtos.FluxoCaixaResumoResponse;
import com.projetoadvogado.financeiro.dto.FinanceiroDtos.MovimentacaoResponse;
import com.projetoadvogado.financeiro.service.FluxoCaixaService;
import com.projetoadvogado.iam.domain.Escritorio;
import com.projetoadvogado.iam.repository.EscritorioRepository;
import com.projetoadvogado.processos.domain.Processo;
import com.projetoadvogado.processos.domain.ProcessoAndamento;
import com.projetoadvogado.processos.domain.ProcessoParte;
import com.projetoadvogado.processos.domain.ProcessoPrazo;
import com.projetoadvogado.processos.repository.ProcessoAndamentoRepository;
import com.projetoadvogado.processos.repository.ProcessoParteRepository;
import com.projetoadvogado.processos.repository.ProcessoPrazoRepository;
import com.projetoadvogado.processos.repository.ProcessoRepository;
import com.projetoadvogado.shared.exception.BusinessException;
import com.projetoadvogado.shared.exception.ResourceNotFoundException;
import com.projetoadvogado.shared.security.AuthenticatedUser;
import com.projetoadvogado.shared.storage.RespostaArquivoUtil.ArquivoDownload;
import com.projetoadvogado.shared.tenancy.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Gerador de relatorios executivos em PDF usando OpenPDF (licenca open-source LGPL/MPL).
 */
@Service
public class RelatorioPdfService {

    private static final Color COR_PRIMARIA = new Color(27, 54, 93);
    private static final Color COR_CABECALHO_TABELA = new Color(230, 236, 245);
    private static final Font FONTE_TITULO = new Font(Font.HELVETICA, 15, Font.BOLD, COR_PRIMARIA);
    private static final Font FONTE_SUBTITULO = new Font(Font.HELVETICA, 10, Font.NORMAL, Color.DARK_GRAY);
    private static final Font FONTE_SECAO = new Font(Font.HELVETICA, 11, Font.BOLD, COR_PRIMARIA);
    private static final Font FONTE_HEADER_TABELA = new Font(Font.HELVETICA, 9, Font.BOLD, COR_PRIMARIA);
    private static final Font FONTE_CORPO = new Font(Font.HELVETICA, 9, Font.NORMAL, Color.BLACK);
    private static final DateTimeFormatter DATA_BR = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATA_HORA_BR = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
            .withZone(ZoneOffset.UTC);

    private final EscritorioRepository escritorioRepository;
    private final ProcessoRepository processoRepository;
    private final ProcessoParteRepository parteRepository;
    private final ProcessoAndamentoRepository andamentoRepository;
    private final ProcessoPrazoRepository prazoRepository;
    private final FluxoCaixaService fluxoCaixaService;

    public RelatorioPdfService(
            EscritorioRepository escritorioRepository,
            ProcessoRepository processoRepository,
            ProcessoParteRepository parteRepository,
            ProcessoAndamentoRepository andamentoRepository,
            ProcessoPrazoRepository prazoRepository,
            FluxoCaixaService fluxoCaixaService
    ) {
        this.escritorioRepository = escritorioRepository;
        this.processoRepository = processoRepository;
        this.parteRepository = parteRepository;
        this.andamentoRepository = andamentoRepository;
        this.prazoRepository = prazoRepository;
        this.fluxoCaixaService = fluxoCaixaService;
    }

    @Transactional(readOnly = true)
    public ArquivoDownload gerarFichaProcessoPdf(UUID processoId) {
        Processo processo = processoRepository.findByIdAndExcluidoEmIsNull(processoId)
                .orElseThrow(() -> new ResourceNotFoundException("Processo nao encontrado."));
        return montarPdfProcesso(processo, true);
    }

    @Transactional(readOnly = true)
    public ArquivoDownload gerarFichaProcessoPortalClientePdf(UUID processoId) {
        UUID clienteId = AuthenticatedUser.requireClienteId();
        Processo processo = processoRepository.findByIdAndClienteIdAndExcluidoEmIsNull(processoId, clienteId)
                .orElseThrow(() -> new ResourceNotFoundException("Processo nao encontrado."));
        return montarPdfProcesso(processo, false);
    }

    @Transactional(readOnly = true)
    public ArquivoDownload gerarFluxoCaixaPdf(LocalDate inicio, LocalDate fim) {
        Escritorio esc = requireEscritorioAtual();
        FluxoCaixaResumoResponse resumo = fluxoCaixaService.obterFluxoCaixa(inicio, fim);
        List<MovimentacaoResponse> movs = fluxoCaixaService.listarMovimentacoes(resumo.dataInicio(), resumo.dataFim());

        byte[] pdf = gerarDocumentoPdf(doc -> {
            adicionarCabecalho(doc, esc, "Demonstrativo de Fluxo de Caixa",
                    "Periodo: " + resumo.dataInicio().format(DATA_BR) + " a " + resumo.dataFim().format(DATA_BR));

            adicionarSecao(doc, "1. Resumo Financeiro");
            PdfPTable kpis = criarTabela(2);
            adicionarLinhaPar(kpis, "Saldo Atual em Contas", formatarMoeda(resumo.saldoAtualContas()));
            adicionarLinhaPar(kpis, "Total de Entradas Realizadas", formatarMoeda(resumo.totalEntradasRealizadas()));
            adicionarLinhaPar(kpis, "Total de Saidas Realizadas", formatarMoeda(resumo.totalSaidasRealizadas()));
            adicionarLinhaPar(kpis, "Saldo Realizado no Periodo", formatarMoeda(resumo.saldoRealizadoPeriodo()));
            adicionarLinhaPar(kpis, "Contas a Receber Previstas", formatarMoeda(resumo.totalAReceberPrevisto()));
            adicionarLinhaPar(kpis, "Contas a Pagar Previstas", formatarMoeda(resumo.totalAPagarPrevisto()));
            adicionarLinhaPar(kpis, "Saldo Projetado Final", formatarMoeda(resumo.saldoProjetadoFinal()));
            doc.add(kpis);

            adicionarSecao(doc, "2. Movimentacoes Realizadas (" + movs.size() + ")");
            if (movs.isEmpty()) {
                doc.add(new Paragraph("Nenhuma movimentacao registrada neste periodo.", FONTE_CORPO));
            } else {
                PdfPTable tabela = criarTabela(4);
                adicionarCabecalhoTabela(tabela, "Data", "Tipo", "Descricao", "Valor");
                for (MovimentacaoResponse m : movs) {
                    adicionarCelula(tabela, m.dataMovimentacao().format(DATA_BR));
                    adicionarCelula(tabela, m.tipo().name());
                    adicionarCelula(tabela, texto(m.descricao()));
                    adicionarCelula(tabela, formatarMoeda(m.valor()));
                }
                doc.add(tabela);
            }
        });

        String nome = "fluxo-caixa-" + resumo.dataInicio() + "-a-" + resumo.dataFim() + ".pdf";
        return new ArquivoDownload(nome, "application/pdf", pdf);
    }

    private ArquivoDownload montarPdfProcesso(Processo p, boolean incluirDadosInternos) {
        Escritorio esc = requireEscritorioAtual();
        List<ProcessoParte> partes = parteRepository.findAllByProcessoIdOrderByPrincipalDescNomeAsc(p.getId());
        List<ProcessoAndamento> andamentos = andamentoRepository.findAllByProcessoIdOrderByDataAndamentoDesc(p.getId());
        List<ProcessoPrazo> prazos = prazoRepository.findAllByProcessoIdOrderByDataLimiteAsc(p.getId());

        byte[] pdf = gerarDocumentoPdf(doc -> {
            String tituloDoc = incluirDadosInternos ? "Ficha Completa do Processo" : "Acompanhamento de Processo (Portal do Cliente)";
            adicionarCabecalho(doc, esc, tituloDoc, "CNJ: " + p.getNumeroCnj());

            adicionarSecao(doc, "1. Dados Gerais");
            PdfPTable dados = criarTabela(2);
            adicionarLinhaPar(dados, "Titulo", texto(p.getTitulo()));
            adicionarLinhaPar(dados, "Cliente", p.getCliente().getNomeRazaoSocial());
            adicionarLinhaPar(dados, "Area do Direito", p.getAreaDireito().name());
            adicionarLinhaPar(dados, "Status / Fase", p.getStatus().name() + " / " + texto(p.getFaseAtual()));
            adicionarLinhaPar(dados, "Tribunal / Vara", texto(p.getTribunal()) + " - " + texto(p.getVaraOrgao()));
            adicionarLinhaPar(dados, "Comarca / UF", texto(p.getComarca()) + " / " + texto(p.getUf()));
            if (p.getAdvogadoResponsavel() != null) {
                adicionarLinhaPar(dados, "Advogado Responsavel", p.getAdvogadoResponsavel().getNomeCompleto());
            }
            if (incluirDadosInternos) {
                adicionarLinhaPar(dados, "Valor da Causa", formatarMoeda(p.getValorCausa()));
                adicionarLinhaPar(dados, "Risco de Perda (Interno)", p.getRiscoPerda() != null ? p.getRiscoPerda().name() : "-");
            }
            doc.add(dados);

            if (incluirDadosInternos && !partes.isEmpty()) {
                adicionarSecao(doc, "2. Partes Envolvidas (" + partes.size() + ")");
                PdfPTable tabPartes = criarTabela(3);
                adicionarCabecalhoTabela(tabPartes, "Nome", "Papel", "Advogado / OAB");
                for (ProcessoParte parte : partes) {
                    adicionarCelula(tabPartes, texto(parte.getNome()));
                    adicionarCelula(tabPartes, parte.getPapel().name());
                    adicionarCelula(tabPartes, (texto(parte.getAdvogadoNome()) + " " + texto(parte.getAdvogadoOab())).trim());
                }
                doc.add(tabPartes);
            }

            adicionarSecao(doc, "Andamentos Processuais (" + andamentos.size() + ")");
            if (andamentos.isEmpty()) {
                doc.add(new Paragraph("Nenhum andamento registrado.", FONTE_CORPO));
            } else {
                PdfPTable tabAnd = criarTabela(3);
                adicionarCabecalhoTabela(tabAnd, "Data", "Titulo", "Descricao");
                for (ProcessoAndamento a : andamentos) {
                    adicionarCelula(tabAnd, DATA_HORA_BR.format(a.getDataAndamento()));
                    adicionarCelula(tabAnd, texto(a.getTitulo()));
                    adicionarCelula(tabAnd, texto(a.getDescricao()));
                }
                doc.add(tabAnd);
            }

            adicionarSecao(doc, "Prazos e Audiencias (" + prazos.size() + ")");
            if (prazos.isEmpty()) {
                doc.add(new Paragraph("Nenhum prazo registrado.", FONTE_CORPO));
            } else {
                PdfPTable tabPr = criarTabela(4);
                adicionarCabecalhoTabela(tabPr, "Data Limite", "Tipo", "Titulo", "Status");
                for (ProcessoPrazo pr : prazos) {
                    adicionarCelula(tabPr, DATA_HORA_BR.format(pr.getDataLimite()));
                    adicionarCelula(tabPr, pr.getTipo().name());
                    adicionarCelula(tabPr, texto(pr.getTitulo()));
                    adicionarCelula(tabPr, pr.getStatus().name());
                }
                doc.add(tabPr);
            }
        });

        String cnjLimpo = p.getNumeroCnj().replaceAll("[^0-9A-Za-z-]", "_");
        return new ArquivoDownload("processo-" + cnjLimpo + ".pdf", "application/pdf", pdf);
    }

    @FunctionalInterface
    private interface PdfConteudoBuilder {
        void construir(Document doc);
    }

    private byte[] gerarDocumentoPdf(PdfConteudoBuilder builder) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, baos);
            doc.open();
            builder.construir(doc);
            Paragraph rodape = new Paragraph(
                    "\nGerado em " + DATA_HORA_BR.format(Instant.now()) + " UTC — Projeto Advogado SaaS",
                    FONTE_SUBTITULO
            );
            rodape.setAlignment(Element.ALIGN_RIGHT);
            doc.add(rodape);
            doc.close();
            return baos.toByteArray();
        } catch (Exception ex) {
            throw new BusinessException("Erro ao gerar relatorio PDF.");
        }
    }

    private Escritorio requireEscritorioAtual() {
        return escritorioRepository.findById(TenantContext.requireCurrentTenant())
                .orElseThrow(() -> new ResourceNotFoundException("Escritorio nao encontrado."));
    }

    private void adicionarCabecalho(Document doc, Escritorio esc, String titulo, String subtitulo) {
        doc.add(new Paragraph(esc.getRazaoSocial(), FONTE_TITULO));
        doc.add(new Paragraph("CNPJ: " + esc.getCnpj() + "   |   " + titulo, FONTE_SUBTITULO));
        doc.add(new Paragraph(subtitulo, FONTE_SUBTITULO));
        doc.add(new Paragraph(" "));
    }

    private void adicionarSecao(Document doc, String titulo) {
        Paragraph p = new Paragraph("\n" + titulo, FONTE_SECAO);
        p.setSpacingAfter(6f);
        doc.add(p);
    }

    private PdfPTable criarTabela(int colunas) {
        PdfPTable table = new PdfPTable(colunas);
        table.setWidthPercentage(100);
        table.setSpacingAfter(8f);
        return table;
    }

    private void adicionarCabecalhoTabela(PdfPTable table, String... colunas) {
        for (String col : colunas) {
            PdfPCell cell = new PdfPCell(new Phrase(col, FONTE_HEADER_TABELA));
            cell.setBackgroundColor(COR_CABECALHO_TABELA);
            cell.setPadding(5f);
            table.addCell(cell);
        }
    }

    private void adicionarLinhaPar(PdfPTable table, String chave, String valor) {
        PdfPCell c1 = new PdfPCell(new Phrase(chave, FONTE_HEADER_TABELA));
        c1.setBackgroundColor(COR_CABECALHO_TABELA);
        c1.setPadding(5f);
        table.addCell(c1);
        adicionarCelula(table, valor);
    }

    private void adicionarCelula(PdfPTable table, String valor) {
        PdfPCell cell = new PdfPCell(new Phrase(valor != null ? valor : "-", FONTE_CORPO));
        cell.setPadding(5f);
        table.addCell(cell);
    }

    private String texto(String s) {
        return (s != null && !s.isBlank()) ? s : "-";
    }

    private String formatarMoeda(BigDecimal valor) {
        NumberFormat nf = NumberFormat.getCurrencyInstance(Locale.of("pt", "BR"));
        return nf.format(valor != null ? valor : BigDecimal.ZERO);
    }
}
