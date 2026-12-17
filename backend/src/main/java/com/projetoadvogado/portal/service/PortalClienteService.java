package com.projetoadvogado.portal.service;

import com.projetoadvogado.contratos.domain.Contrato;
import com.projetoadvogado.contratos.repository.ContratoParcelaRepository;
import com.projetoadvogado.contratos.repository.ContratoRepository;
import com.projetoadvogado.portal.dto.PortalClienteDtos.AndamentoPortal;
import com.projetoadvogado.portal.dto.PortalClienteDtos.ContratoPortal;
import com.projetoadvogado.portal.dto.PortalClienteDtos.DocumentoPortal;
import com.projetoadvogado.portal.dto.PortalClienteDtos.ParcelaPortal;
import com.projetoadvogado.portal.dto.PortalClienteDtos.PrazoPortal;
import com.projetoadvogado.portal.dto.PortalClienteDtos.ProcessoDetalhePortal;
import com.projetoadvogado.portal.dto.PortalClienteDtos.ProcessoResumoPortal;
import com.projetoadvogado.processos.domain.Processo;
import com.projetoadvogado.processos.domain.ProcessoDocumento;
import com.projetoadvogado.processos.repository.ProcessoAndamentoRepository;
import com.projetoadvogado.processos.repository.ProcessoDocumentoRepository;
import com.projetoadvogado.processos.repository.ProcessoPrazoRepository;
import com.projetoadvogado.processos.repository.ProcessoRepository;
import com.projetoadvogado.shared.exception.ResourceNotFoundException;
import com.projetoadvogado.shared.security.AuthenticatedUser;
import com.projetoadvogado.shared.storage.ArmazenamentoArquivos;
import com.projetoadvogado.shared.storage.RespostaArquivoUtil.ArquivoDownload;
import com.projetoadvogado.shared.tenancy.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Servico do Portal do Cliente com protecao Anti-IDOR:
 * toda consulta usa exclusivamente o clienteId assinado no token JWT (AuthenticatedUser.requireClienteId()).
 */
@Service
public class PortalClienteService {

    private final ProcessoRepository processoRepository;
    private final ProcessoAndamentoRepository andamentoRepository;
    private final ProcessoPrazoRepository prazoRepository;
    private final ProcessoDocumentoRepository documentoRepository;
    private final ContratoRepository contratoRepository;
    private final ContratoParcelaRepository parcelaRepository;
    private final ArmazenamentoArquivos armazenamento;

    public PortalClienteService(
            ProcessoRepository processoRepository,
            ProcessoAndamentoRepository andamentoRepository,
            ProcessoPrazoRepository prazoRepository,
            ProcessoDocumentoRepository documentoRepository,
            ContratoRepository contratoRepository,
            ContratoParcelaRepository parcelaRepository,
            ArmazenamentoArquivos armazenamento
    ) {
        this.processoRepository = processoRepository;
        this.andamentoRepository = andamentoRepository;
        this.prazoRepository = prazoRepository;
        this.documentoRepository = documentoRepository;
        this.contratoRepository = contratoRepository;
        this.parcelaRepository = parcelaRepository;
        this.armazenamento = armazenamento;
    }

    @Transactional(readOnly = true)
    public List<ProcessoResumoPortal> listarMeusProcessos() {
        UUID clienteId = AuthenticatedUser.requireClienteId();
        return processoRepository.findAllByClienteIdAndExcluidoEmIsNullOrderByCriadoEmDesc(clienteId)
                .stream()
                .map(this::toResumo)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProcessoDetalhePortal detalharMeuProcesso(UUID processoId) {
        UUID clienteId = AuthenticatedUser.requireClienteId();
        Processo p = requireMeuProcesso(processoId, clienteId);

        List<AndamentoPortal> andamentos = andamentoRepository
                .findAllByProcessoIdOrderByDataAndamentoDesc(p.getId())
                .stream()
                .map(a -> new AndamentoPortal(a.getId(), a.getDataAndamento(), a.getTitulo(), a.getDescricao()))
                .toList();

        List<PrazoPortal> prazos = prazoRepository
                .findAllByProcessoIdOrderByDataLimiteAsc(p.getId())
                .stream()
                .map(pr -> new PrazoPortal(pr.getId(), pr.getTipo(), pr.getTitulo(), pr.getDataLimite(), pr.getStatus()))
                .toList();

        List<DocumentoPortal> documentos = documentoRepository
                .findAllByProcessoIdAndVisivelClienteTrueAndExcluidoEmIsNullOrderByCriadoEmDesc(p.getId())
                .stream()
                .map(d -> new DocumentoPortal(
                        d.getId(), d.getNomeArquivo(), d.getTipoPeca(),
                        d.getTipoConteudo(), d.getTamanhoEmBytes(), d.getCriadoEm()))
                .toList();

        return new ProcessoDetalhePortal(
                p.getId(),
                p.getNumeroCnj(),
                p.getTitulo(),
                p.getAreaDireito(),
                p.getTribunal(),
                p.getVaraOrgao(),
                p.getComarca(),
                p.getUf(),
                p.getFaseAtual(),
                p.getStatus(),
                p.getDataDistribuicao(),
                p.getAdvogadoResponsavel() != null ? p.getAdvogadoResponsavel().getNomeCompleto() : null,
                andamentos,
                prazos,
                documentos
        );
    }

    @Transactional(readOnly = true)
    public ArquivoDownload baixarDocumentoDoMeuProcesso(UUID processoId, UUID documentoId) {
        UUID clienteId = AuthenticatedUser.requireClienteId();
        requireMeuProcesso(processoId, clienteId);

        ProcessoDocumento doc = documentoRepository
                .findByIdAndProcessoIdAndVisivelClienteTrueAndExcluidoEmIsNull(documentoId, processoId)
                .orElseThrow(() -> new ResourceNotFoundException("Documento nao encontrado para este processo."));

        byte[] bytes = armazenamento.baixar(TenantContext.requireCurrentTenant(), doc.getChaveArquivo());
        return new ArquivoDownload(doc.getNomeArquivo(), doc.getTipoConteudo(), bytes);
    }

    @Transactional(readOnly = true)
    public List<ContratoPortal> listarMeusContratos() {
        UUID clienteId = AuthenticatedUser.requireClienteId();
        return contratoRepository.findAllByClienteIdAndExcluidoEmIsNullOrderByDataInicioDesc(clienteId)
                .stream()
                .map(this::toContratoPortal)
                .toList();
    }

    private Processo requireMeuProcesso(UUID processoId, UUID clienteId) {
        return processoRepository.findByIdAndClienteIdAndExcluidoEmIsNull(processoId, clienteId)
                .orElseThrow(() -> new ResourceNotFoundException("Processo nao encontrado."));
    }

    private ProcessoResumoPortal toResumo(Processo p) {
        return new ProcessoResumoPortal(
                p.getId(),
                p.getNumeroCnj(),
                p.getTitulo(),
                p.getAreaDireito(),
                p.getTribunal(),
                p.getVaraOrgao(),
                p.getComarca(),
                p.getUf(),
                p.getFaseAtual(),
                p.getStatus(),
                p.getDataDistribuicao(),
                p.getAdvogadoResponsavel() != null ? p.getAdvogadoResponsavel().getNomeCompleto() : null
        );
    }

    private ContratoPortal toContratoPortal(Contrato c) {
        List<ParcelaPortal> parcelas = parcelaRepository
                .findAllByContratoIdOrderByNumeroParcelaAsc(c.getId())
                .stream()
                .map(p -> new ParcelaPortal(
                        p.getId(), p.getNumeroParcela(), p.getDataVencimento(), p.getValor(), p.getStatus()))
                .toList();
        return new ContratoPortal(
                c.getId(),
                c.getNumeroContrato(),
                c.getTitulo(),
                c.getModalidadeCobranca(),
                c.getValorTotal(),
                c.getDataInicio(),
                c.getDataFim(),
                c.getStatus(),
                parcelas
        );
    }
}
