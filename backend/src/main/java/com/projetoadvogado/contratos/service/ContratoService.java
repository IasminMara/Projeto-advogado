package com.projetoadvogado.contratos.service;

import com.projetoadvogado.clientes.domain.Cliente;
import com.projetoadvogado.clientes.repository.ClienteRepository;
import com.projetoadvogado.contratos.domain.Contrato;
import com.projetoadvogado.contratos.domain.ContratoParcela;
import com.projetoadvogado.contratos.dto.ContratoDtos.ContratoRequest;
import com.projetoadvogado.contratos.dto.ContratoDtos.ContratoResponse;
import com.projetoadvogado.contratos.dto.ContratoDtos.GerarParcelasRequest;
import com.projetoadvogado.contratos.dto.ContratoDtos.ParcelaResponse;
import com.projetoadvogado.contratos.repository.ContratoParcelaRepository;
import com.projetoadvogado.contratos.repository.ContratoRepository;
import com.projetoadvogado.financeiro.domain.CategoriaFinanceira;
import com.projetoadvogado.financeiro.domain.ContaReceber;
import com.projetoadvogado.financeiro.domain.Fornecedor;
import com.projetoadvogado.financeiro.repository.CategoriaFinanceiraRepository;
import com.projetoadvogado.financeiro.repository.ContaReceberRepository;
import com.projetoadvogado.financeiro.repository.FornecedorRepository;
import com.projetoadvogado.rh.domain.Funcionario;
import com.projetoadvogado.rh.repository.FuncionarioRepository;
import com.projetoadvogado.shared.exception.BusinessException;
import com.projetoadvogado.shared.exception.ConflictException;
import com.projetoadvogado.shared.exception.ResourceNotFoundException;
import com.projetoadvogado.shared.storage.ArmazenamentoArquivos;
import com.projetoadvogado.shared.storage.RespostaArquivoUtil;
import com.projetoadvogado.shared.storage.RespostaArquivoUtil.ArquivoDownload;
import com.projetoadvogado.shared.tenancy.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class ContratoService {

    private final ContratoRepository contratoRepository;
    private final ContratoParcelaRepository parcelaRepository;
    private final ClienteRepository clienteRepository;
    private final FornecedorRepository fornecedorRepository;
    private final FuncionarioRepository funcionarioRepository;
    private final ContaReceberRepository contaReceberRepository;
    private final CategoriaFinanceiraRepository categoriaFinanceiraRepository;
    private final ArmazenamentoArquivos armazenamento;

    public ContratoService(
            ContratoRepository contratoRepository,
            ContratoParcelaRepository parcelaRepository,
            ClienteRepository clienteRepository,
            FornecedorRepository fornecedorRepository,
            FuncionarioRepository funcionarioRepository,
            ContaReceberRepository contaReceberRepository,
            CategoriaFinanceiraRepository categoriaFinanceiraRepository,
            ArmazenamentoArquivos armazenamento
    ) {
        this.contratoRepository = contratoRepository;
        this.parcelaRepository = parcelaRepository;
        this.clienteRepository = clienteRepository;
        this.fornecedorRepository = fornecedorRepository;
        this.funcionarioRepository = funcionarioRepository;
        this.contaReceberRepository = contaReceberRepository;
        this.categoriaFinanceiraRepository = categoriaFinanceiraRepository;
        this.armazenamento = armazenamento;
    }

    @Transactional(readOnly = true)
    public List<ContratoResponse> listar(UUID clienteId) {
        List<Contrato> contratos = clienteId != null
                ? contratoRepository.findAllByClienteIdAndExcluidoEmIsNullOrderByDataInicioDesc(clienteId)
                : contratoRepository.findAllByExcluidoEmIsNullOrderByDataInicioDesc();
        return contratos.stream().map(c -> toResponse(c, List.of())).toList();
    }

    @Transactional(readOnly = true)
    public ContratoResponse buscarPorId(UUID id) {
        Contrato c = contratoRepository.findByIdAndExcluidoEmIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Contrato nao encontrado."));
        List<ParcelaResponse> parcelas = parcelaRepository.findAllByContratoIdOrderByNumeroParcelaAsc(c.getId())
                .stream().map(this::toParcelaResponse).toList();
        return toResponse(c, parcelas);
    }

    @Transactional
    public ContratoResponse criar(ContratoRequest req) {
        String numero = req.numeroContrato().trim();
        if (contratoRepository.existsByNumeroContratoIgnoreCaseAndExcluidoEmIsNull(numero)) {
            throw new ConflictException("Ja existe um contrato com o numero " + numero);
        }
        Contrato contrato = new Contrato();
        applyFields(contrato, req, numero);
        Contrato salvo = contratoRepository.save(contrato);
        return toResponse(salvo, List.of());
    }

    @Transactional
    public ContratoResponse atualizar(UUID id, ContratoRequest req) {
        Contrato contrato = contratoRepository.findByIdAndExcluidoEmIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Contrato nao encontrado."));
        applyFields(contrato, req, req.numeroContrato().trim());
        Contrato salvo = contratoRepository.save(contrato);
        List<ParcelaResponse> parcelas = parcelaRepository.findAllByContratoIdOrderByNumeroParcelaAsc(salvo.getId())
                .stream().map(this::toParcelaResponse).toList();
        return toResponse(salvo, parcelas);
    }

    /**
     * Divide o valorTotal do contrato em N parcelas mensais.
     * Eventual diferenca de arredondamento de centavos e ajustada na ultima parcela.
     */
    @Transactional
    public List<ParcelaResponse> gerarParcelas(UUID contratoId, GerarParcelasRequest req) {
        Contrato contrato = contratoRepository.findByIdAndExcluidoEmIsNull(contratoId)
                .orElseThrow(() -> new ResourceNotFoundException("Contrato nao encontrado."));

        if (parcelaRepository.existsByContratoId(contrato.getId())) {
            throw new ConflictException("Este contrato ja possui parcelas geradas.");
        }
        if (contrato.getValorTotal() == null || contrato.getValorTotal().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Informe um valorTotal maior que zero no contrato antes de gerar parcelas.");
        }

        int n = req.quantidadeParcelas();
        BigDecimal valorTotal = contrato.getValorTotal();
        BigDecimal valorBase = valorTotal.divide(BigDecimal.valueOf(n), 2, RoundingMode.DOWN);
        BigDecimal diferencaCentavos = valorTotal.subtract(valorBase.multiply(BigDecimal.valueOf(n)));

        List<ContratoParcela> novas = new ArrayList<>(n);
        for (int i = 1; i <= n; i++) {
            ContratoParcela p = new ContratoParcela();
            p.setContrato(contrato);
            p.setNumeroParcela(i);
            p.setDataVencimento(req.primeiroVencimento().plusMonths(i - 1L));
            p.setValor(i == n ? valorBase.add(diferencaCentavos) : valorBase);
            p.setStatus(ContratoParcela.Status.PREVISTA);
            novas.add(p);
        }

        List<ContratoParcela> salvas = parcelaRepository.saveAll(novas);
        gerarContasReceberDasParcelas(contrato, salvas);
        return salvas.stream()
                .map(this::toParcelaResponse)
                .toList();
    }

    private void gerarContasReceberDasParcelas(Contrato contrato, List<ContratoParcela> parcelas) {
        if (contrato.getTipoContrato() != Contrato.TipoContrato.HONORARIOS_CLIENTE) {
            return;
        }
        List<CategoriaFinanceira> receitas =
                categoriaFinanceiraRepository.findAllByTipoOrderByCodigoAsc(CategoriaFinanceira.Tipo.RECEITA);
        if (receitas.isEmpty()) {
            return;
        }
        CategoriaFinanceira categoriaReceita = receitas.getFirst();
        LocalDate hoje = LocalDate.now();
        int totalParcelas = parcelas.size();

        List<ContaReceber> titulos = new ArrayList<>(totalParcelas);
        for (ContratoParcela parcela : parcelas) {
            ContaReceber cr = new ContaReceber();
            cr.setCliente(contrato.getCliente());
            cr.setContrato(contrato);
            cr.setCategoria(categoriaReceita);
            cr.setDescricao("Parcela " + parcela.getNumeroParcela() + "/" + totalParcelas + " - " + contrato.getTitulo());
            cr.setNumeroDocumento(contrato.getNumeroContrato() + "-P" + parcela.getNumeroParcela());
            cr.setValorOriginal(parcela.getValor());
            cr.setDataEmissao(hoje);
            cr.setDataCompetencia(parcela.getDataVencimento());
            cr.setDataVencimento(parcela.getDataVencimento());
            cr.setStatus(ContaReceber.Status.PENDENTE);
            titulos.add(cr);
        }
        contaReceberRepository.saveAll(titulos);
    }

    @Transactional(readOnly = true)
    public List<ParcelaResponse> listarParcelas(UUID contratoId) {
        if (contratoRepository.findByIdAndExcluidoEmIsNull(contratoId).isEmpty()) {
            throw new ResourceNotFoundException("Contrato nao encontrado.");
        }
        return parcelaRepository.findAllByContratoIdOrderByNumeroParcelaAsc(contratoId).stream()
                .map(this::toParcelaResponse)
                .toList();
    }

    @Transactional
    public ContratoResponse alterarStatus(UUID id, Contrato.Status status) {
        Contrato contrato = contratoRepository.findByIdAndExcluidoEmIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Contrato nao encontrado."));
        contrato.setStatus(status);
        return toResponse(contratoRepository.save(contrato), List.of());
    }

    @Transactional
    public ContratoResponse uploadDocumento(UUID id, MultipartFile arquivo) {
        Contrato contrato = contratoRepository.findByIdAndExcluidoEmIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Contrato nao encontrado."));
        ArmazenamentoArquivos.ArquivoSalvo salvo = armazenamento.salvar(
                TenantContext.requireCurrentTenant(), "contratos", arquivo);
        contrato.setChaveDocumento(salvo.chaveArquivo());
        Contrato atualizado = contratoRepository.save(contrato);
        List<ParcelaResponse> parcelas = parcelaRepository.findAllByContratoIdOrderByNumeroParcelaAsc(id)
                .stream().map(this::toParcelaResponse).toList();
        return toResponse(atualizado, parcelas);
    }

    @Transactional(readOnly = true)
    public ArquivoDownload baixarDocumento(UUID id) {
        Contrato contrato = contratoRepository.findByIdAndExcluidoEmIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Contrato nao encontrado."));
        if (contrato.getChaveDocumento() == null || contrato.getChaveDocumento().isBlank()) {
            throw new ResourceNotFoundException("Este contrato ainda nao possui documento anexado.");
        }
        byte[] bytes = armazenamento.baixar(TenantContext.requireCurrentTenant(), contrato.getChaveDocumento());
        return new ArquivoDownload(
                RespostaArquivoUtil.extrairNomeDaChave(contrato.getChaveDocumento()),
                "application/octet-stream",
                bytes
        );
    }

    @Transactional
    public void remover(UUID id) {
        Contrato contrato = contratoRepository.findByIdAndExcluidoEmIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Contrato nao encontrado."));
        contrato.setStatus(Contrato.Status.CANCELADO);
        contrato.marcarExcluido();
        contratoRepository.save(contrato);
    }

    private void applyFields(Contrato c, ContratoRequest req, String numero) {
        if (req.tipoContrato() == Contrato.TipoContrato.HONORARIOS_CLIENTE && req.clienteId() == null) {
            throw new BusinessException("Contratos de HONORARIOS_CLIENTE exigem um clienteId vinculado.");
        }

        Cliente cliente = req.clienteId() != null
                ? clienteRepository.findByIdAndExcluidoEmIsNull(req.clienteId())
                .orElseThrow(() -> new ResourceNotFoundException("Cliente nao encontrado neste escritorio."))
                : null;
        Fornecedor fornecedor = req.fornecedorId() != null
                ? fornecedorRepository.findByIdAndExcluidoEmIsNull(req.fornecedorId())
                .orElseThrow(() -> new ResourceNotFoundException("Fornecedor nao encontrado neste escritorio."))
                : null;
        Funcionario funcionario = req.funcionarioId() != null
                ? funcionarioRepository.findByIdAndExcluidoEmIsNull(req.funcionarioId())
                .orElseThrow(() -> new ResourceNotFoundException("Funcionario nao encontrado neste escritorio."))
                : null;

        c.setNumeroContrato(numero);
        c.setTipoContrato(req.tipoContrato());
        c.setCliente(cliente);
        c.setFornecedor(fornecedor);
        c.setFuncionario(funcionario);
        c.setTitulo(req.titulo().trim());
        c.setObjeto(req.objeto());
        c.setModalidadeCobranca(req.modalidadeCobranca());
        c.setValorTotal(req.valorTotal() != null ? req.valorTotal() : BigDecimal.ZERO);
        c.setPercentualExito(req.percentualExito());
        c.setDataInicio(req.dataInicio());
        c.setDataFim(req.dataFim());
        c.setRenovacaoAutomatica(Boolean.TRUE.equals(req.renovacaoAutomatica()));
        c.setStatus(req.status() != null ? req.status() : Contrato.Status.ATIVO);
        c.setObservacoes(req.observacoes());
    }

    private ParcelaResponse toParcelaResponse(ContratoParcela p) {
        return new ParcelaResponse(p.getId(), p.getNumeroParcela(), p.getDataVencimento(), p.getValor(), p.getStatus());
    }

    private ContratoResponse toResponse(Contrato c, List<ParcelaResponse> parcelas) {
        return new ContratoResponse(
                c.getId(),
                c.getNumeroContrato(),
                c.getTipoContrato(),
                c.getCliente() != null ? c.getCliente().getId() : null,
                c.getCliente() != null ? c.getCliente().getNomeRazaoSocial() : null,
                c.getFornecedor() != null ? c.getFornecedor().getId() : null,
                c.getFornecedor() != null ? c.getFornecedor().getRazaoSocial() : null,
                c.getFuncionario() != null ? c.getFuncionario().getId() : null,
                c.getFuncionario() != null ? c.getFuncionario().getNomeCompleto() : null,
                c.getTitulo(),
                c.getObjeto(),
                c.getModalidadeCobranca(),
                c.getValorTotal(),
                c.getPercentualExito(),
                c.getDataInicio(),
                c.getDataFim(),
                c.isRenovacaoAutomatica(),
                c.getStatus(),
                c.getChaveDocumento(),
                c.getObservacoes(),
                parcelas
        );
    }
}
