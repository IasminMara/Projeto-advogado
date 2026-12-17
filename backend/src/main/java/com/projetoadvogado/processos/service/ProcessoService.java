package com.projetoadvogado.processos.service;

import com.projetoadvogado.clientes.domain.Cliente;
import com.projetoadvogado.clientes.repository.ClienteRepository;
import com.projetoadvogado.contratos.domain.Contrato;
import com.projetoadvogado.contratos.repository.ContratoRepository;
import com.projetoadvogado.processos.domain.*;
import com.projetoadvogado.processos.dto.ProcessoDtos.*;
import com.projetoadvogado.processos.repository.*;
import com.projetoadvogado.rh.domain.Funcionario;
import com.projetoadvogado.rh.repository.FuncionarioRepository;
import com.projetoadvogado.shared.exception.ConflictException;
import com.projetoadvogado.shared.exception.ResourceNotFoundException;
import com.projetoadvogado.shared.storage.ArmazenamentoArquivos;
import com.projetoadvogado.shared.storage.RespostaArquivoUtil.ArquivoDownload;
import com.projetoadvogado.shared.tenancy.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class ProcessoService {

    private final ProcessoRepository processoRepository;
    private final ProcessoParteRepository parteRepository;
    private final ProcessoAndamentoRepository andamentoRepository;
    private final ProcessoPrazoRepository prazoRepository;
    private final ProcessoResponsavelRepository responsavelRepository;
    private final ProcessoDocumentoRepository documentoRepository;
    private final ClienteRepository clienteRepository;
    private final ContratoRepository contratoRepository;
    private final FuncionarioRepository funcionarioRepository;
    private final ArmazenamentoArquivos armazenamento;

    public ProcessoService(
            ProcessoRepository processoRepository,
            ProcessoParteRepository parteRepository,
            ProcessoAndamentoRepository andamentoRepository,
            ProcessoPrazoRepository prazoRepository,
            ProcessoResponsavelRepository responsavelRepository,
            ProcessoDocumentoRepository documentoRepository,
            ClienteRepository clienteRepository,
            ContratoRepository contratoRepository,
            FuncionarioRepository funcionarioRepository,
            ArmazenamentoArquivos armazenamento
    ) {
        this.processoRepository = processoRepository;
        this.parteRepository = parteRepository;
        this.andamentoRepository = andamentoRepository;
        this.prazoRepository = prazoRepository;
        this.responsavelRepository = responsavelRepository;
        this.documentoRepository = documentoRepository;
        this.clienteRepository = clienteRepository;
        this.contratoRepository = contratoRepository;
        this.funcionarioRepository = funcionarioRepository;
        this.armazenamento = armazenamento;
    }

    @Transactional(readOnly = true)
    public List<ProcessoResponse> listar(Processo.Status status, UUID clienteId) {
        List<Processo> lista;
        if (status != null) {
            lista = processoRepository.findAllByStatusAndExcluidoEmIsNullOrderByCriadoEmDesc(status);
        } else if (clienteId != null) {
            lista = processoRepository.findAllByClienteIdAndExcluidoEmIsNullOrderByCriadoEmDesc(clienteId);
        } else {
            lista = processoRepository.findAllByExcluidoEmIsNullOrderByCriadoEmDesc();
        }
        return lista.stream().map(p -> toResponse(p, List.of(), List.of(), List.of())).toList();
    }

    @Transactional(readOnly = true)
    public ProcessoResponse buscarPorId(UUID id) {
        Processo p = requireProcesso(id);
        List<ParteResponse> partes = parteRepository.findAllByProcessoIdOrderByPrincipalDescNomeAsc(id)
                .stream().map(this::toParteResponse).toList();
        List<AndamentoResponse> andamentos = andamentoRepository.findAllByProcessoIdOrderByDataAndamentoDesc(id)
                .stream().map(this::toAndamentoResponse).toList();
        List<PrazoResponse> prazos = prazoRepository.findAllByProcessoIdOrderByDataLimiteAsc(id)
                .stream().map(this::toPrazoResponse).toList();
        return toResponse(p, partes, andamentos, prazos);
    }

    @Transactional
    public ProcessoResponse criar(ProcessoRequest req) {
        String cnj = req.numeroCnj().trim();
        if (processoRepository.existsByNumeroCnjIgnoreCaseAndExcluidoEmIsNull(cnj)) {
            throw new ConflictException("Ja existe um processo cadastrado com o numero CNJ " + cnj);
        }
        Processo p = new Processo();
        applyFields(p, req, cnj);
        return toResponse(processoRepository.save(p), List.of(), List.of(), List.of());
    }

    @Transactional
    public ProcessoResponse atualizar(UUID id, ProcessoRequest req) {
        Processo p = requireProcesso(id);
        applyFields(p, req, req.numeroCnj().trim());
        return toResponse(processoRepository.save(p), List.of(), List.of(), List.of());
    }

    @Transactional
    public ProcessoResponse alterarStatus(UUID id, Processo.Status status, String faseAtual) {
        Processo p = requireProcesso(id);
        p.setStatus(status);
        if (faseAtual != null && !faseAtual.isBlank()) {
            p.setFaseAtual(faseAtual.trim());
        }
        return toResponse(processoRepository.save(p), List.of(), List.of(), List.of());
    }

    @Transactional
    public void arquivar(UUID id) {
        Processo p = requireProcesso(id);
        p.setStatus(Processo.Status.ARQUIVADO);
        p.marcarExcluido();
        processoRepository.save(p);
    }

    @Transactional(readOnly = true)
    public List<ParteResponse> listarPartes(UUID processoId) {
        requireProcesso(processoId);
        return parteRepository.findAllByProcessoIdOrderByPrincipalDescNomeAsc(processoId)
                .stream().map(this::toParteResponse).toList();
    }

    @Transactional
    public ParteResponse adicionarParte(UUID processoId, ParteRequest req) {
        Processo p = requireProcesso(processoId);
        Cliente cliente = req.clienteId() != null
                ? clienteRepository.findByIdAndExcluidoEmIsNull(req.clienteId())
                .orElseThrow(() -> new ResourceNotFoundException("Cliente nao encontrado."))
                : null;

        ProcessoParte parte = new ProcessoParte();
        parte.setProcesso(p);
        parte.setCliente(cliente);
        parte.setNome(req.nome().trim());
        parte.setCpfCnpj(req.cpfCnpj());
        parte.setPapel(req.papel());
        parte.setAdvogadoNome(req.advogadoNome());
        parte.setAdvogadoOab(req.advogadoOab());
        parte.setPrincipal(Boolean.TRUE.equals(req.principal()));
        return toParteResponse(parteRepository.save(parte));
    }

    // --- Equipe do Processo (processo_responsaveis N:N) ---

    @Transactional(readOnly = true)
    public List<ResponsavelResponse> listarResponsaveis(UUID processoId) {
        requireProcesso(processoId);
        return responsavelRepository.findAllByProcessoIdAndExcluidoEmIsNullOrderByCriadoEmAsc(processoId)
                .stream().map(this::toResponsavelResponse).toList();
    }

    @Transactional
    public ResponsavelResponse adicionarResponsavel(UUID processoId, ResponsavelRequest req) {
        Processo p = requireProcesso(processoId);
        Funcionario func = funcionarioRepository.findByIdAndExcluidoEmIsNull(req.funcionarioId())
                .orElseThrow(() -> new ResourceNotFoundException("Funcionario nao encontrado."));

        ProcessoResponsavel existente = responsavelRepository
                .findByProcessoIdAndFuncionarioId(processoId, func.getId())
                .orElse(null);
        if (existente != null && existente.getExcluidoEm() == null) {
            throw new ConflictException("Este funcionario ja faz parte da equipe deste processo.");
        }

        ProcessoResponsavel pr = new ProcessoResponsavel();
        pr.setProcesso(p);
        pr.setFuncionario(func);
        pr.setPapel(req.papel() != null ? req.papel() : ProcessoResponsavel.Papel.CO_RESPONSAVEL);
        return toResponsavelResponse(responsavelRepository.save(pr));
    }

    @Transactional
    public void removerResponsavel(UUID processoId, UUID responsavelId) {
        requireProcesso(processoId);
        ProcessoResponsavel pr = responsavelRepository
                .findByIdAndProcessoIdAndExcluidoEmIsNull(responsavelId, processoId)
                .orElseThrow(() -> new ResourceNotFoundException("Responsavel do processo nao encontrado."));
        pr.marcarExcluido();
        responsavelRepository.save(pr);
    }

    // --- Documentos / Pecas do Processo (processo_documentos) ---

    @Transactional(readOnly = true)
    public List<DocumentoResponse> listarDocumentos(UUID processoId) {
        requireProcesso(processoId);
        return documentoRepository.findAllByProcessoIdAndExcluidoEmIsNullOrderByCriadoEmDesc(processoId)
                .stream().map(this::toDocumentoResponse).toList();
    }

    @Transactional
    public DocumentoResponse anexarDocumento(UUID processoId, DocumentoRequest req) {
        Processo p = requireProcesso(processoId);
        ProcessoAndamento andamento = req.andamentoId() != null
                ? andamentoRepository.findById(req.andamentoId())
                .orElseThrow(() -> new ResourceNotFoundException("Andamento nao encontrado."))
                : null;

        ProcessoDocumento doc = new ProcessoDocumento();
        doc.setProcesso(p);
        doc.setAndamento(andamento);
        doc.setNomeArquivo(req.nomeArquivo().trim());
        doc.setTipoPeca(req.tipoPeca().trim());
        doc.setChaveArquivo(req.chaveArquivo().trim());
        doc.setTipoConteudo(req.tipoConteudo());
        doc.setTamanhoEmBytes(req.tamanhoEmBytes());
        doc.setVisivelCliente(req.visivelCliente() == null || req.visivelCliente());
        return toDocumentoResponse(documentoRepository.save(doc));
    }

    @Transactional
    public DocumentoResponse uploadDocumento(
            UUID processoId,
            MultipartFile arquivo,
            String tipoPeca,
            UUID andamentoId,
            boolean visivelCliente
    ) {
        Processo p = requireProcesso(processoId);
        ProcessoAndamento andamento = andamentoId != null
                ? andamentoRepository.findById(andamentoId)
                .orElseThrow(() -> new ResourceNotFoundException("Andamento nao encontrado."))
                : null;

        ArmazenamentoArquivos.ArquivoSalvo salvo = armazenamento.salvar(
                TenantContext.requireCurrentTenant(), "processos", arquivo);

        ProcessoDocumento doc = new ProcessoDocumento();
        doc.setProcesso(p);
        doc.setAndamento(andamento);
        doc.setNomeArquivo(salvo.nomeArquivo());
        doc.setTipoPeca(tipoPeca != null && !tipoPeca.isBlank() ? tipoPeca.trim() : "PECA_PROCESSUAL");
        doc.setChaveArquivo(salvo.chaveArquivo());
        doc.setTipoConteudo(salvo.tipoConteudo());
        doc.setTamanhoEmBytes(salvo.tamanhoEmBytes());
        doc.setVisivelCliente(visivelCliente);
        return toDocumentoResponse(documentoRepository.save(doc));
    }

    @Transactional(readOnly = true)
    public ArquivoDownload baixarDocumento(UUID processoId, UUID documentoId) {
        requireProcesso(processoId);
        ProcessoDocumento doc = documentoRepository
                .findByIdAndProcessoIdAndExcluidoEmIsNull(documentoId, processoId)
                .orElseThrow(() -> new ResourceNotFoundException("Documento do processo nao encontrado."));
        byte[] bytes = armazenamento.baixar(TenantContext.requireCurrentTenant(), doc.getChaveArquivo());
        return new ArquivoDownload(doc.getNomeArquivo(), doc.getTipoConteudo(), bytes);
    }

    @Transactional
    public void removerDocumento(UUID processoId, UUID documentoId) {
        requireProcesso(processoId);
        ProcessoDocumento doc = documentoRepository
                .findByIdAndProcessoIdAndExcluidoEmIsNull(documentoId, processoId)
                .orElseThrow(() -> new ResourceNotFoundException("Documento do processo nao encontrado."));
        doc.marcarExcluido();
        documentoRepository.save(doc);
    }

    @Transactional(readOnly = true)
    public List<AndamentoResponse> listarAndamentos(UUID processoId) {
        requireProcesso(processoId);
        return andamentoRepository.findAllByProcessoIdOrderByDataAndamentoDesc(processoId)
                .stream().map(this::toAndamentoResponse).toList();
    }

    @Transactional
    public AndamentoResponse registrarAndamento(UUID processoId, AndamentoRequest req) {
        Processo p = requireProcesso(processoId);
        ProcessoAndamento a = new ProcessoAndamento();
        a.setProcesso(p);
        a.setDataAndamento(req.dataAndamento() != null ? req.dataAndamento() : Instant.now());
        a.setTitulo(req.titulo().trim());
        a.setDescricao(req.descricao());
        a.setOrigem(req.origem() != null ? req.origem() : ProcessoAndamento.Origem.MANUAL);
        return toAndamentoResponse(andamentoRepository.save(a));
    }

    @Transactional(readOnly = true)
    public List<PrazoResponse> listarPrazosDoProcesso(UUID processoId) {
        requireProcesso(processoId);
        return prazoRepository.findAllByProcessoIdOrderByDataLimiteAsc(processoId)
                .stream().map(this::toPrazoResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<PrazoResponse> listarAgendaPrazos(ProcessoPrazo.Status status) {
        List<ProcessoPrazo> prazos = status != null
                ? prazoRepository.findAllByStatusOrderByDataLimiteAsc(status)
                : prazoRepository.findAllByOrderByDataLimiteAsc();
        return prazos.stream().map(this::toPrazoResponse).toList();
    }

    @Transactional
    public PrazoResponse criarPrazo(UUID processoId, PrazoRequest req) {
        Processo p = requireProcesso(processoId);
        Funcionario resp = req.responsavelId() != null
                ? funcionarioRepository.findByIdAndExcluidoEmIsNull(req.responsavelId())
                .orElseThrow(() -> new ResourceNotFoundException("Funcionario responsavel nao encontrado."))
                : null;

        ProcessoPrazo prazo = new ProcessoPrazo();
        prazo.setProcesso(p);
        prazo.setResponsavel(resp);
        prazo.setTipo(req.tipo());
        prazo.setTitulo(req.titulo().trim());
        prazo.setDescricao(req.descricao());
        prazo.setDataInicio(req.dataInicio());
        prazo.setDataLimite(req.dataLimite());
        prazo.setPrioridade(req.prioridade() != null ? req.prioridade() : ProcessoPrazo.Prioridade.MEDIA);
        prazo.setStatus(ProcessoPrazo.Status.PENDENTE);
        return toPrazoResponse(prazoRepository.save(prazo));
    }

    @Transactional
    public PrazoResponse concluirPrazo(UUID prazoId) {
        ProcessoPrazo prazo = prazoRepository.findById(prazoId)
                .orElseThrow(() -> new ResourceNotFoundException("Prazo nao encontrado."));
        prazo.setStatus(ProcessoPrazo.Status.CONCLUIDO);
        return toPrazoResponse(prazoRepository.save(prazo));
    }

    private Processo requireProcesso(UUID id) {
        return processoRepository.findByIdAndExcluidoEmIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Processo nao encontrado."));
    }

    private void applyFields(Processo p, ProcessoRequest req, String cnj) {
        Cliente cliente = clienteRepository.findByIdAndExcluidoEmIsNull(req.clienteId())
                .orElseThrow(() -> new ResourceNotFoundException("Cliente nao encontrado neste escritorio."));
        Contrato contrato = req.contratoId() != null
                ? contratoRepository.findByIdAndExcluidoEmIsNull(req.contratoId())
                .orElseThrow(() -> new ResourceNotFoundException("Contrato nao encontrado."))
                : null;
        Funcionario adv = req.advogadoResponsavelId() != null
                ? funcionarioRepository.findByIdAndExcluidoEmIsNull(req.advogadoResponsavelId())
                .orElseThrow(() -> new ResourceNotFoundException("Advogado responsavel nao encontrado."))
                : null;

        p.setNumeroCnj(cnj);
        p.setTitulo(req.titulo().trim());
        p.setCliente(cliente);
        p.setContrato(contrato);
        p.setAdvogadoResponsavel(adv);
        p.setAreaDireito(req.areaDireito());
        p.setTribunal(req.tribunal());
        p.setVaraOrgao(req.varaOrgao());
        p.setComarca(req.comarca());
        p.setUf(req.uf() != null ? req.uf().toUpperCase() : null);
        p.setFaseAtual(req.faseAtual());
        p.setStatus(req.status() != null ? req.status() : Processo.Status.ATIVO);
        p.setValorCausa(req.valorCausa());
        p.setRiscoPerda(req.riscoPerda());
        p.setDataDistribuicao(req.dataDistribuicao());
        p.setSegredoJustica(Boolean.TRUE.equals(req.segredoJustica()));
        p.setObservacoes(req.observacoes());
    }

    private ParteResponse toParteResponse(ProcessoParte pp) {
        return new ParteResponse(
                pp.getId(),
                pp.getCliente() != null ? pp.getCliente().getId() : null,
                pp.getNome(),
                pp.getCpfCnpj(),
                pp.getPapel(),
                pp.getAdvogadoNome(),
                pp.getAdvogadoOab(),
                pp.isPrincipal()
        );
    }

    private ResponsavelResponse toResponsavelResponse(ProcessoResponsavel pr) {
        return new ResponsavelResponse(
                pr.getId(),
                pr.getProcesso().getId(),
                pr.getFuncionario().getId(),
                pr.getFuncionario().getNomeCompleto(),
                pr.getPapel()
        );
    }

    private DocumentoResponse toDocumentoResponse(ProcessoDocumento d) {
        return new DocumentoResponse(
                d.getId(),
                d.getProcesso().getId(),
                d.getAndamento() != null ? d.getAndamento().getId() : null,
                d.getNomeArquivo(),
                d.getTipoPeca(),
                d.getChaveArquivo(),
                d.getTipoConteudo(),
                d.getTamanhoEmBytes(),
                d.isVisivelCliente(),
                d.getCriadoEm()
        );
    }

    private AndamentoResponse toAndamentoResponse(ProcessoAndamento a) {
        return new AndamentoResponse(
                a.getId(), a.getDataAndamento(), a.getTitulo(), a.getDescricao(), a.getOrigem(), a.getCriadoPorId()
        );
    }

    private PrazoResponse toPrazoResponse(ProcessoPrazo pr) {
        return new PrazoResponse(
                pr.getId(),
                pr.getProcesso().getId(),
                pr.getProcesso().getNumeroCnj(),
                pr.getProcesso().getTitulo(),
                pr.getResponsavel() != null ? pr.getResponsavel().getId() : null,
                pr.getResponsavel() != null ? pr.getResponsavel().getNomeCompleto() : null,
                pr.getTipo(),
                pr.getTitulo(),
                pr.getDescricao(),
                pr.getDataInicio(),
                pr.getDataLimite(),
                pr.getPrioridade(),
                pr.getStatus()
        );
    }

    private ProcessoResponse toResponse(
            Processo p,
            List<ParteResponse> partes,
            List<AndamentoResponse> andamentos,
            List<PrazoResponse> prazos
    ) {
        return new ProcessoResponse(
                p.getId(),
                p.getNumeroCnj(),
                p.getTitulo(),
                p.getCliente().getId(),
                p.getCliente().getNomeRazaoSocial(),
                p.getContrato() != null ? p.getContrato().getId() : null,
                p.getAdvogadoResponsavel() != null ? p.getAdvogadoResponsavel().getId() : null,
                p.getAdvogadoResponsavel() != null ? p.getAdvogadoResponsavel().getNomeCompleto() : null,
                p.getAreaDireito(),
                p.getTribunal(),
                p.getVaraOrgao(),
                p.getComarca(),
                p.getUf(),
                p.getFaseAtual(),
                p.getStatus(),
                p.getValorCausa(),
                p.getRiscoPerda(),
                p.getDataDistribuicao(),
                p.isSegredoJustica(),
                p.getObservacoes(),
                partes,
                andamentos,
                prazos
        );
    }
}
