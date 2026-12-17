package com.projetoadvogado.financeiro.service;

import com.projetoadvogado.contratos.domain.Contrato;
import com.projetoadvogado.contratos.repository.ContratoRepository;
import com.projetoadvogado.financeiro.domain.*;
import com.projetoadvogado.financeiro.dto.FinanceiroDtos.BaixaContaPagarRequest;
import com.projetoadvogado.financeiro.dto.FinanceiroDtos.ContaPagarRequest;
import com.projetoadvogado.financeiro.dto.FinanceiroDtos.ContaPagarResponse;
import com.projetoadvogado.financeiro.repository.*;
import com.projetoadvogado.rh.domain.Funcionario;
import com.projetoadvogado.rh.repository.FuncionarioRepository;
import com.projetoadvogado.shared.audit.AuditService;
import com.projetoadvogado.shared.exception.BusinessException;
import com.projetoadvogado.shared.exception.ResourceNotFoundException;
import com.projetoadvogado.shared.storage.ArmazenamentoArquivos;
import com.projetoadvogado.shared.storage.RespostaArquivoUtil;
import com.projetoadvogado.shared.storage.RespostaArquivoUtil.ArquivoDownload;
import com.projetoadvogado.shared.tenancy.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ContasPagarService {

    private final ContaPagarRepository contaPagarRepository;
    private final FornecedorRepository fornecedorRepository;
    private final FuncionarioRepository funcionarioRepository;
    private final ContratoRepository contratoRepository;
    private final CategoriaFinanceiraRepository categoriaRepository;
    private final CentroCustoRepository centroCustoRepository;
    private final ContaBancariaRepository contaBancariaRepository;
    private final MovimentacaoFinanceiraRepository movimentacaoRepository;
    private final AuditService auditService;
    private final ArmazenamentoArquivos armazenamento;

    public ContasPagarService(
            ContaPagarRepository contaPagarRepository,
            FornecedorRepository fornecedorRepository,
            FuncionarioRepository funcionarioRepository,
            ContratoRepository contratoRepository,
            CategoriaFinanceiraRepository categoriaRepository,
            CentroCustoRepository centroCustoRepository,
            ContaBancariaRepository contaBancariaRepository,
            MovimentacaoFinanceiraRepository movimentacaoRepository,
            AuditService auditService,
            ArmazenamentoArquivos armazenamento
    ) {
        this.contaPagarRepository = contaPagarRepository;
        this.fornecedorRepository = fornecedorRepository;
        this.funcionarioRepository = funcionarioRepository;
        this.contratoRepository = contratoRepository;
        this.categoriaRepository = categoriaRepository;
        this.centroCustoRepository = centroCustoRepository;
        this.contaBancariaRepository = contaBancariaRepository;
        this.movimentacaoRepository = movimentacaoRepository;
        this.auditService = auditService;
        this.armazenamento = armazenamento;
    }

    @Transactional(readOnly = true)
    public List<ContaPagarResponse> listar(ContaPagar.Status status) {
        List<ContaPagar> lista = status != null
                ? contaPagarRepository.findAllByStatusAndExcluidoEmIsNullOrderByDataVencimentoAsc(status)
                : contaPagarRepository.findAllByExcluidoEmIsNullOrderByDataVencimentoAsc();
        return lista.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ContaPagarResponse buscarPorId(UUID id) {
        return toResponse(contaPagarRepository.findByIdAndExcluidoEmIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Conta a pagar nao encontrada.")));
    }

    @Transactional
    public ContaPagarResponse criar(ContaPagarRequest req) {
        ContaPagar cp = new ContaPagar();
        applyFields(cp, req);
        cp.setStatus(ContaPagar.Status.PENDENTE);
        return toResponse(contaPagarRepository.save(cp));
    }

    @Transactional
    public ContaPagarResponse atualizar(UUID id, ContaPagarRequest req) {
        ContaPagar cp = contaPagarRepository.findByIdAndExcluidoEmIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Conta a pagar nao encontrada."));
        if (cp.getStatus() == ContaPagar.Status.PAGO) {
            throw new BusinessException("Nao e possivel editar uma conta a pagar ja liquidada.");
        }
        applyFields(cp, req);
        return toResponse(contaPagarRepository.save(cp));
    }

    private void applyFields(ContaPagar cp, ContaPagarRequest req) {
        CategoriaFinanceira cat = categoriaRepository.findById(req.categoriaId())
                .orElseThrow(() -> new ResourceNotFoundException("Categoria financeira nao encontrada."));
        Fornecedor forn = req.fornecedorId() != null
                ? fornecedorRepository.findByIdAndExcluidoEmIsNull(req.fornecedorId())
                .orElseThrow(() -> new ResourceNotFoundException("Fornecedor nao encontrado."))
                : null;
        Funcionario func = req.funcionarioId() != null
                ? funcionarioRepository.findByIdAndExcluidoEmIsNull(req.funcionarioId())
                .orElseThrow(() -> new ResourceNotFoundException("Funcionario nao encontrado."))
                : null;
        Contrato ctr = req.contratoId() != null
                ? contratoRepository.findByIdAndExcluidoEmIsNull(req.contratoId())
                .orElseThrow(() -> new ResourceNotFoundException("Contrato nao encontrado."))
                : null;
        CentroCusto cc = req.centroCustoId() != null
                ? centroCustoRepository.findById(req.centroCustoId())
                .orElseThrow(() -> new ResourceNotFoundException("Centro de custo nao encontrado."))
                : null;

        LocalDate hoje = LocalDate.now();
        cp.setFornecedor(forn);
        cp.setFuncionario(func);
        cp.setContrato(ctr);
        cp.setCategoria(cat);
        cp.setCentroCusto(cc);
        cp.setDescricao(req.descricao().trim());
        cp.setNumeroDocumento(req.numeroDocumento());
        cp.setValorOriginal(req.valorOriginal());
        cp.setDataEmissao(req.dataEmissao() != null ? req.dataEmissao() : hoje);
        cp.setDataCompetencia(req.dataCompetencia() != null ? req.dataCompetencia() : req.dataVencimento());
        cp.setDataVencimento(req.dataVencimento());
        cp.setFormaPagamento(req.formaPagamento());
        cp.setChaveComprovante(req.chaveComprovante());
        cp.setObservacoes(req.observacoes());
    }

    /**
     * Efetua baixa (total ou parcial) de uma conta a pagar:
     * 1. Atualiza valorPago e status da conta a pagar
     * 2. Registra uma MovimentacaoFinanceira de SAIDA (Fluxo de Caixa Realizado)
     * 3. Debita o saldoAtual da ContaBancaria selecionada
     */
    @Transactional
    public ContaPagarResponse baixar(UUID id, BaixaContaPagarRequest req) {
        ContaPagar cp = contaPagarRepository.findByIdAndExcluidoEmIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Conta a pagar nao encontrada."));

        if (cp.getStatus() == ContaPagar.Status.PAGO || cp.getStatus() == ContaPagar.Status.CANCELADO) {
            throw new BusinessException("Esta conta a pagar ja foi liquidada ou cancelada.");
        }

        ContaBancaria contaBancaria = contaBancariaRepository.findById(req.contaBancariaId())
                .orElseThrow(() -> new ResourceNotFoundException("Conta bancaria nao encontrada."));

        BigDecimal juros = req.jurosMulta() != null ? req.jurosMulta() : BigDecimal.ZERO;
        BigDecimal desconto = req.desconto() != null ? req.desconto() : BigDecimal.ZERO;

        cp.setJurosMulta(cp.getJurosMulta().add(juros));
        cp.setDesconto(cp.getDesconto().add(desconto));
        cp.setValorPago(cp.getValorPago().add(req.valorPago()));
        cp.setDataPagamento(req.dataPagamento());
        if (req.formaPagamento() != null) {
            cp.setFormaPagamento(req.formaPagamento());
        }
        if (req.chaveComprovante() != null && !req.chaveComprovante().isBlank()) {
            cp.setChaveComprovante(req.chaveComprovante().trim());
        }

        if (cp.getSaldoEmAberto().compareTo(BigDecimal.ZERO) <= 0) {
            cp.setStatus(ContaPagar.Status.PAGO);
        } else {
            cp.setStatus(ContaPagar.Status.PARCIAL);
        }
        contaPagarRepository.save(cp);

        // Registra SAIDA no fluxo de caixa realizado
        MovimentacaoFinanceira mov = new MovimentacaoFinanceira();
        mov.setContaBancaria(contaBancaria);
        mov.setCategoria(cp.getCategoria());
        mov.setCentroCusto(cp.getCentroCusto());
        mov.setContaPagar(cp);
        mov.setTipo(MovimentacaoFinanceira.Tipo.SAIDA);
        mov.setDataMovimentacao(req.dataPagamento());
        mov.setDataCompetencia(cp.getDataCompetencia());
        mov.setValor(req.valorPago());
        mov.setDescricao("Pagamento: " + cp.getDescricao());
        movimentacaoRepository.save(mov);

        // Atualiza saldo atual da conta bancaria
        contaBancaria.setSaldoAtual(contaBancaria.getSaldoAtual().subtract(req.valorPago()));
        contaBancariaRepository.save(contaBancaria);

        auditService.registrar(
                "CONTA_PAGAR",
                cp.getId(),
                "BAIXA_PAGAMENTO",
                null,
                Map.of("valorPago", req.valorPago(), "status", cp.getStatus().name(), "contaBancaria", contaBancaria.getNome())
        );

        return toResponse(cp);
    }

    @Transactional
    public ContaPagarResponse cancelar(UUID id) {
        ContaPagar cp = contaPagarRepository.findByIdAndExcluidoEmIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Conta a pagar nao encontrada."));
        if (cp.getStatus() == ContaPagar.Status.PAGO) {
            throw new BusinessException("Nao e possivel cancelar uma conta ja paga.");
        }
        cp.setStatus(ContaPagar.Status.CANCELADO);
        return toResponse(contaPagarRepository.save(cp));
    }

    @Transactional
    public ContaPagarResponse uploadComprovante(UUID id, MultipartFile arquivo) {
        ContaPagar cp = contaPagarRepository.findByIdAndExcluidoEmIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Conta a pagar nao encontrada."));
        ArmazenamentoArquivos.ArquivoSalvo salvo = armazenamento.salvar(
                TenantContext.requireCurrentTenant(), "financeiro", arquivo);
        cp.setChaveComprovante(salvo.chaveArquivo());
        return toResponse(contaPagarRepository.save(cp));
    }

    @Transactional(readOnly = true)
    public ArquivoDownload baixarComprovante(UUID id) {
        ContaPagar cp = contaPagarRepository.findByIdAndExcluidoEmIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Conta a pagar nao encontrada."));
        if (cp.getChaveComprovante() == null || cp.getChaveComprovante().isBlank()) {
            throw new ResourceNotFoundException("Esta conta a pagar ainda nao possui comprovante anexado.");
        }
        byte[] bytes = armazenamento.baixar(TenantContext.requireCurrentTenant(), cp.getChaveComprovante());
        return new ArquivoDownload(
                RespostaArquivoUtil.extrairNomeDaChave(cp.getChaveComprovante()),
                "application/octet-stream",
                bytes
        );
    }

    @Transactional
    public void remover(UUID id) {
        ContaPagar cp = contaPagarRepository.findByIdAndExcluidoEmIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Conta a pagar nao encontrada."));
        if (cp.getStatus() == ContaPagar.Status.PAGO) {
            throw new BusinessException("Nao e possivel remover uma conta ja paga.");
        }
        cp.setStatus(ContaPagar.Status.CANCELADO);
        cp.marcarExcluido();
        contaPagarRepository.save(cp);
    }

    private ContaPagarResponse toResponse(ContaPagar cp) {
        return new ContaPagarResponse(
                cp.getId(),
                cp.getDescricao(),
                cp.getNumeroDocumento(),
                cp.getFornecedor() != null ? cp.getFornecedor().getId() : null,
                cp.getFornecedor() != null ? cp.getFornecedor().getRazaoSocial() : null,
                cp.getFuncionario() != null ? cp.getFuncionario().getId() : null,
                cp.getFuncionario() != null ? cp.getFuncionario().getNomeCompleto() : null,
                cp.getCategoria().getId(),
                cp.getCategoria().getNome(),
                cp.getValorOriginal(),
                cp.getJurosMulta(),
                cp.getDesconto(),
                cp.getValorPago(),
                cp.getSaldoEmAberto(),
                cp.getDataEmissao(),
                cp.getDataCompetencia(),
                cp.getDataVencimento(),
                cp.getDataPagamento(),
                cp.getFormaPagamento(),
                cp.getChaveComprovante(),
                cp.getStatus(),
                cp.getObservacoes()
        );
    }
}
