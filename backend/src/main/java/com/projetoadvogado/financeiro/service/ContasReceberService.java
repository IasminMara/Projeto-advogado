package com.projetoadvogado.financeiro.service;

import com.projetoadvogado.clientes.domain.Cliente;
import com.projetoadvogado.clientes.repository.ClienteRepository;
import com.projetoadvogado.contratos.domain.Contrato;
import com.projetoadvogado.contratos.repository.ContratoRepository;
import com.projetoadvogado.financeiro.domain.*;
import com.projetoadvogado.financeiro.dto.FinanceiroDtos.BaixaContaReceberRequest;
import com.projetoadvogado.financeiro.dto.FinanceiroDtos.ContaReceberRequest;
import com.projetoadvogado.financeiro.dto.FinanceiroDtos.ContaReceberResponse;
import com.projetoadvogado.financeiro.repository.*;
import com.projetoadvogado.shared.exception.BusinessException;
import com.projetoadvogado.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class ContasReceberService {

    private final ContaReceberRepository contaReceberRepository;
    private final ClienteRepository clienteRepository;
    private final ContratoRepository contratoRepository;
    private final CategoriaFinanceiraRepository categoriaRepository;
    private final CentroCustoRepository centroCustoRepository;
    private final ContaBancariaRepository contaBancariaRepository;
    private final MovimentacaoFinanceiraRepository movimentacaoRepository;

    public ContasReceberService(
            ContaReceberRepository contaReceberRepository,
            ClienteRepository clienteRepository,
            ContratoRepository contratoRepository,
            CategoriaFinanceiraRepository categoriaRepository,
            CentroCustoRepository centroCustoRepository,
            ContaBancariaRepository contaBancariaRepository,
            MovimentacaoFinanceiraRepository movimentacaoRepository
    ) {
        this.contaReceberRepository = contaReceberRepository;
        this.clienteRepository = clienteRepository;
        this.contratoRepository = contratoRepository;
        this.categoriaRepository = categoriaRepository;
        this.centroCustoRepository = centroCustoRepository;
        this.contaBancariaRepository = contaBancariaRepository;
        this.movimentacaoRepository = movimentacaoRepository;
    }

    @Transactional(readOnly = true)
    public List<ContaReceberResponse> listar(ContaReceber.Status status) {
        List<ContaReceber> lista = status != null
                ? contaReceberRepository.findAllByStatusAndExcluidoEmIsNullOrderByDataVencimentoAsc(status)
                : contaReceberRepository.findAllByExcluidoEmIsNullOrderByDataVencimentoAsc();
        return lista.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ContaReceberResponse buscarPorId(UUID id) {
        return toResponse(contaReceberRepository.findByIdAndExcluidoEmIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Conta a receber nao encontrada.")));
    }

    @Transactional
    public ContaReceberResponse criar(ContaReceberRequest req) {
        ContaReceber cr = new ContaReceber();
        applyFields(cr, req);
        cr.setStatus(ContaReceber.Status.PENDENTE);
        return toResponse(contaReceberRepository.save(cr));
    }

    @Transactional
    public ContaReceberResponse atualizar(UUID id, ContaReceberRequest req) {
        ContaReceber cr = contaReceberRepository.findByIdAndExcluidoEmIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Conta a receber nao encontrada."));
        if (cr.getStatus() == ContaReceber.Status.RECEBIDO) {
            throw new BusinessException("Nao e possivel editar uma conta a receber ja liquidada.");
        }
        applyFields(cr, req);
        return toResponse(contaReceberRepository.save(cr));
    }

    @Transactional
    public ContaReceberResponse cancelar(UUID id) {
        ContaReceber cr = contaReceberRepository.findByIdAndExcluidoEmIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Conta a receber nao encontrada."));
        if (cr.getStatus() == ContaReceber.Status.RECEBIDO) {
            throw new BusinessException("Nao e possivel cancelar uma conta ja recebida.");
        }
        cr.setStatus(ContaReceber.Status.CANCELADO);
        return toResponse(contaReceberRepository.save(cr));
    }

    @Transactional
    public void remover(UUID id) {
        ContaReceber cr = contaReceberRepository.findByIdAndExcluidoEmIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Conta a receber nao encontrada."));
        if (cr.getStatus() == ContaReceber.Status.RECEBIDO) {
            throw new BusinessException("Nao e possivel remover uma conta ja recebida.");
        }
        cr.setStatus(ContaReceber.Status.CANCELADO);
        cr.marcarExcluido();
        contaReceberRepository.save(cr);
    }

    private void applyFields(ContaReceber cr, ContaReceberRequest req) {
        CategoriaFinanceira cat = categoriaRepository.findById(req.categoriaId())
                .orElseThrow(() -> new ResourceNotFoundException("Categoria financeira nao encontrada."));
        Cliente cliente = req.clienteId() != null
                ? clienteRepository.findByIdAndExcluidoEmIsNull(req.clienteId())
                .orElseThrow(() -> new ResourceNotFoundException("Cliente nao encontrado."))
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
        cr.setCliente(cliente);
        cr.setContrato(ctr);
        cr.setCategoria(cat);
        cr.setCentroCusto(cc);
        cr.setDescricao(req.descricao().trim());
        cr.setNumeroDocumento(req.numeroDocumento());
        cr.setValorOriginal(req.valorOriginal());
        cr.setDataEmissao(req.dataEmissao() != null ? req.dataEmissao() : hoje);
        cr.setDataCompetencia(req.dataCompetencia() != null ? req.dataCompetencia() : req.dataVencimento());
        cr.setDataVencimento(req.dataVencimento());
        cr.setFormaPagamento(req.formaPagamento());
        cr.setChaveComprovante(req.chaveComprovante());
        cr.setObservacoes(req.observacoes());
    }

    /**
     * Registra o recebimento de uma conta a receber:
     * 1. Atualiza valorRecebido e status
     * 2. Cria MovimentacaoFinanceira de ENTRADA
     * 3. Credita o saldoAtual da ContaBancaria
     */
    @Transactional
    public ContaReceberResponse receber(UUID id, BaixaContaReceberRequest req) {
        ContaReceber cr = contaReceberRepository.findByIdAndExcluidoEmIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Conta a receber nao encontrada."));

        if (cr.getStatus() == ContaReceber.Status.RECEBIDO || cr.getStatus() == ContaReceber.Status.CANCELADO) {
            throw new BusinessException("Esta conta a receber ja foi recebida ou cancelada.");
        }

        ContaBancaria contaBancaria = contaBancariaRepository.findById(req.contaBancariaId())
                .orElseThrow(() -> new ResourceNotFoundException("Conta bancaria nao encontrada."));

        cr.setValorRecebido(cr.getValorRecebido().add(req.valorRecebido()));
        cr.setDataRecebimento(req.dataRecebimento());
        if (req.formaPagamento() != null) {
            cr.setFormaPagamento(req.formaPagamento());
        }
        if (req.chaveComprovante() != null && !req.chaveComprovante().isBlank()) {
            cr.setChaveComprovante(req.chaveComprovante().trim());
        }
        cr.setStatus(cr.getSaldoEmAberto().compareTo(BigDecimal.ZERO) <= 0
                ? ContaReceber.Status.RECEBIDO
                : ContaReceber.Status.PARCIAL);
        contaReceberRepository.save(cr);

        MovimentacaoFinanceira mov = new MovimentacaoFinanceira();
        mov.setContaBancaria(contaBancaria);
        mov.setCategoria(cr.getCategoria());
        mov.setCentroCusto(cr.getCentroCusto());
        mov.setContaReceber(cr);
        mov.setTipo(MovimentacaoFinanceira.Tipo.ENTRADA);
        mov.setDataMovimentacao(req.dataRecebimento());
        mov.setDataCompetencia(cr.getDataCompetencia());
        mov.setValor(req.valorRecebido());
        mov.setDescricao("Recebimento: " + cr.getDescricao());
        movimentacaoRepository.save(mov);

        contaBancaria.setSaldoAtual(contaBancaria.getSaldoAtual().add(req.valorRecebido()));
        contaBancariaRepository.save(contaBancaria);

        return toResponse(cr);
    }

    private ContaReceberResponse toResponse(ContaReceber cr) {
        return new ContaReceberResponse(
                cr.getId(),
                cr.getDescricao(),
                cr.getNumeroDocumento(),
                cr.getCliente() != null ? cr.getCliente().getId() : null,
                cr.getCliente() != null ? cr.getCliente().getNomeRazaoSocial() : null,
                cr.getCategoria().getId(),
                cr.getCategoria().getNome(),
                cr.getValorOriginal(),
                cr.getValorRecebido(),
                cr.getSaldoEmAberto(),
                cr.getDataEmissao(),
                cr.getDataCompetencia(),
                cr.getDataVencimento(),
                cr.getDataRecebimento(),
                cr.getFormaPagamento(),
                cr.getChaveComprovante(),
                cr.getStatus(),
                cr.getObservacoes()
        );
    }
}
