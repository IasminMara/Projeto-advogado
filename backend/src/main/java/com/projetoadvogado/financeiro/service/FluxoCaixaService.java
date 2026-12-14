package com.projetoadvogado.financeiro.service;

import com.projetoadvogado.financeiro.domain.ContaBancaria;
import com.projetoadvogado.financeiro.domain.ContaPagar;
import com.projetoadvogado.financeiro.domain.ContaReceber;
import com.projetoadvogado.financeiro.domain.MovimentacaoFinanceira;
import com.projetoadvogado.financeiro.dto.FinanceiroDtos.FluxoCaixaDiaItem;
import com.projetoadvogado.financeiro.dto.FinanceiroDtos.FluxoCaixaResumoResponse;
import com.projetoadvogado.financeiro.dto.FinanceiroDtos.MovimentacaoResponse;
import com.projetoadvogado.financeiro.repository.ContaBancariaRepository;
import com.projetoadvogado.financeiro.repository.ContaPagarRepository;
import com.projetoadvogado.financeiro.repository.ContaReceberRepository;
import com.projetoadvogado.financeiro.repository.MovimentacaoFinanceiraRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class FluxoCaixaService {

    private static final List<ContaPagar.Status> STATUS_PAGAR_ABERTO =
            List.of(ContaPagar.Status.PENDENTE, ContaPagar.Status.PARCIAL, ContaPagar.Status.ATRASADO);
    private static final List<ContaReceber.Status> STATUS_RECEBER_ABERTO =
            List.of(ContaReceber.Status.PENDENTE, ContaReceber.Status.PARCIAL, ContaReceber.Status.ATRASADO);

    private final ContaBancariaRepository contaBancariaRepository;
    private final MovimentacaoFinanceiraRepository movimentacaoRepository;
    private final ContaPagarRepository contaPagarRepository;
    private final ContaReceberRepository contaReceberRepository;

    public FluxoCaixaService(
            ContaBancariaRepository contaBancariaRepository,
            MovimentacaoFinanceiraRepository movimentacaoRepository,
            ContaPagarRepository contaPagarRepository,
            ContaReceberRepository contaReceberRepository
    ) {
        this.contaBancariaRepository = contaBancariaRepository;
        this.movimentacaoRepository = movimentacaoRepository;
        this.contaPagarRepository = contaPagarRepository;
        this.contaReceberRepository = contaReceberRepository;
    }

    @Transactional(readOnly = true)
    public List<MovimentacaoResponse> listarMovimentacoes(LocalDate inicio, LocalDate fim) {
        LocalDate dtIni = inicio != null ? inicio : LocalDate.now().withDayOfMonth(1);
        LocalDate dtFim = fim != null ? fim : LocalDate.now().plusMonths(1).withDayOfMonth(1).minusDays(1);

        return movimentacaoRepository
                .findAllByDataMovimentacaoBetweenOrderByDataMovimentacaoDescCreatedAtDesc(dtIni, dtFim)
                .stream()
                .map(m -> new MovimentacaoResponse(
                        m.getId(),
                        m.getContaBancaria().getId(),
                        m.getContaBancaria().getNome(),
                        m.getCategoria() != null ? m.getCategoria().getNome() : null,
                        m.getTipo(),
                        m.getDataMovimentacao(),
                        m.getDataCompetencia(),
                        m.getValor(),
                        m.getDescricao(),
                        m.isConciliado()
                ))
                .toList();
    }

    /**
     * Consolida o Fluxo de Caixa Realizado (movimentacoes) e Projetado (contas em aberto)
     * para o periodo informado, agrupado tambem dia a dia.
     */
    @Transactional(readOnly = true)
    public FluxoCaixaResumoResponse obterFluxoCaixa(LocalDate inicio, LocalDate fim) {
        LocalDate dtIni = inicio != null ? inicio : LocalDate.now().withDayOfMonth(1);
        LocalDate dtFim = fim != null ? fim : dtIni.plusMonths(1).minusDays(1);

        BigDecimal saldoAtualContas = contaBancariaRepository.findAllByAtivoTrueOrderByNomeAsc().stream()
                .map(ContaBancaria::getSaldoAtual)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<MovimentacaoFinanceira> movs = movimentacaoRepository
                .findAllByDataMovimentacaoBetweenOrderByDataMovimentacaoDescCreatedAtDesc(dtIni, dtFim);
        List<ContaPagar> pagarAberto = contaPagarRepository
                .findAllByStatusInAndDataVencimentoBetweenAndDeletedAtIsNull(STATUS_PAGAR_ABERTO, dtIni, dtFim);
        List<ContaReceber> receberAberto = contaReceberRepository
                .findAllByStatusInAndDataVencimentoBetweenAndDeletedAtIsNull(STATUS_RECEBER_ABERTO, dtIni, dtFim);

        Map<LocalDate, BigDecimal[]> porDia = new TreeMap<>();
        // [0]=entradasReal, [1]=saidasReal, [2]=entradasPrev, [3]=saidasPrev

        BigDecimal totalEntradasReal = BigDecimal.ZERO;
        BigDecimal totalSaidasReal = BigDecimal.ZERO;
        for (MovimentacaoFinanceira m : movs) {
            BigDecimal[] acc = porDia.computeIfAbsent(m.getDataMovimentacao(), FluxoCaixaService::zeroArray);
            if (m.getTipo() == MovimentacaoFinanceira.Tipo.ENTRADA) {
                acc[0] = acc[0].add(m.getValor());
                totalEntradasReal = totalEntradasReal.add(m.getValor());
            } else if (m.getTipo() == MovimentacaoFinanceira.Tipo.SAIDA) {
                acc[1] = acc[1].add(m.getValor());
                totalSaidasReal = totalSaidasReal.add(m.getValor());
            }
        }

        BigDecimal totalAReceberPrev = BigDecimal.ZERO;
        for (ContaReceber cr : receberAberto) {
            BigDecimal aberto = cr.getSaldoEmAberto();
            BigDecimal[] acc = porDia.computeIfAbsent(cr.getDataVencimento(), FluxoCaixaService::zeroArray);
            acc[2] = acc[2].add(aberto);
            totalAReceberPrev = totalAReceberPrev.add(aberto);
        }

        BigDecimal totalAPagarPrev = BigDecimal.ZERO;
        for (ContaPagar cp : pagarAberto) {
            BigDecimal aberto = cp.getSaldoEmAberto();
            BigDecimal[] acc = porDia.computeIfAbsent(cp.getDataVencimento(), FluxoCaixaService::zeroArray);
            acc[3] = acc[3].add(aberto);
            totalAPagarPrev = totalAPagarPrev.add(aberto);
        }

        List<FluxoCaixaDiaItem> linhaDoTempo = porDia.entrySet().stream()
                .map(e -> {
                    BigDecimal[] v = e.getValue();
                    BigDecimal saldoDia = v[0].subtract(v[1]).add(v[2]).subtract(v[3]);
                    return new FluxoCaixaDiaItem(e.getKey(), v[0], v[1], v[2], v[3], saldoDia);
                })
                .toList();

        BigDecimal saldoRealizadoPeriodo = totalEntradasReal.subtract(totalSaidasReal);
        BigDecimal saldoProjetadoFinal = saldoAtualContas.add(totalAReceberPrev).subtract(totalAPagarPrev);

        return new FluxoCaixaResumoResponse(
                dtIni,
                dtFim,
                saldoAtualContas,
                totalEntradasReal,
                totalSaidasReal,
                saldoRealizadoPeriodo,
                totalAReceberPrev,
                totalAPagarPrev,
                saldoProjetadoFinal,
                linhaDoTempo
        );
    }

    private static BigDecimal[] zeroArray(LocalDate ignored) {
        return new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO};
    }
}
