package com.projetoadvogado.relatorios.service;

import com.projetoadvogado.clientes.domain.Cliente;
import com.projetoadvogado.clientes.repository.ClienteRepository;
import com.projetoadvogado.contratos.domain.Contrato;
import com.projetoadvogado.contratos.repository.ContratoRepository;
import com.projetoadvogado.financeiro.domain.ContaBancaria;
import com.projetoadvogado.financeiro.domain.ContaPagar;
import com.projetoadvogado.financeiro.domain.ContaReceber;
import com.projetoadvogado.financeiro.domain.MovimentacaoFinanceira;
import com.projetoadvogado.financeiro.repository.ContaBancariaRepository;
import com.projetoadvogado.financeiro.repository.ContaPagarRepository;
import com.projetoadvogado.financeiro.repository.ContaReceberRepository;
import com.projetoadvogado.financeiro.repository.MovimentacaoFinanceiraRepository;
import com.projetoadvogado.processos.domain.Processo;
import com.projetoadvogado.processos.domain.ProcessoPrazo;
import com.projetoadvogado.processos.domain.Tarefa;
import com.projetoadvogado.processos.repository.ProcessoPrazoRepository;
import com.projetoadvogado.processos.repository.ProcessoRepository;
import com.projetoadvogado.processos.repository.TarefaRepository;
import com.projetoadvogado.relatorios.dto.RelatorioDtos.DashboardGerencialResponse;
import com.projetoadvogado.relatorios.dto.RelatorioDtos.MesFluxoResumo;
import com.projetoadvogado.rh.domain.FuncionarioStatus;
import com.projetoadvogado.rh.repository.FuncionarioRepository;
import com.projetoadvogado.shared.security.AuthenticatedUser;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class DashboardGerencialService {

    private static final DateTimeFormatter MES_FMT = DateTimeFormatter.ofPattern("MM/yyyy");

    private final ClienteRepository clienteRepository;
    private final ProcessoRepository processoRepository;
    private final ContratoRepository contratoRepository;
    private final FuncionarioRepository funcionarioRepository;
    private final ProcessoPrazoRepository prazoRepository;
    private final TarefaRepository tarefaRepository;
    private final ContaBancariaRepository contaBancariaRepository;
    private final ContaPagarRepository contaPagarRepository;
    private final ContaReceberRepository contaReceberRepository;
    private final MovimentacaoFinanceiraRepository movimentacaoRepository;

    public DashboardGerencialService(
            ClienteRepository clienteRepository,
            ProcessoRepository processoRepository,
            ContratoRepository contratoRepository,
            FuncionarioRepository funcionarioRepository,
            ProcessoPrazoRepository prazoRepository,
            TarefaRepository tarefaRepository,
            ContaBancariaRepository contaBancariaRepository,
            ContaPagarRepository contaPagarRepository,
            ContaReceberRepository contaReceberRepository,
            MovimentacaoFinanceiraRepository movimentacaoRepository
    ) {
        this.clienteRepository = clienteRepository;
        this.processoRepository = processoRepository;
        this.contratoRepository = contratoRepository;
        this.funcionarioRepository = funcionarioRepository;
        this.prazoRepository = prazoRepository;
        this.tarefaRepository = tarefaRepository;
        this.contaBancariaRepository = contaBancariaRepository;
        this.contaPagarRepository = contaPagarRepository;
        this.contaReceberRepository = contaReceberRepository;
        this.movimentacaoRepository = movimentacaoRepository;
    }

    @Transactional(readOnly = true)
    public DashboardGerencialResponse obterDashboard() {
        if ("CLIENTE".equals(AuthenticatedUser.currentTipoAcesso())) {
            throw new AccessDeniedException("Dashboard gerencial disponivel apenas para a equipe do escritorio.");
        }

        long clientesAtivos = clienteRepository.findAllByExcluidoEmIsNullOrderByNomeRazaoSocialAsc().stream()
                .filter(c -> c.getStatus() == Cliente.Status.ATIVO)
                .count();

        List<Processo> processos = processoRepository.findAllByExcluidoEmIsNullOrderByCriadoEmDesc();
        long processosAtivos = processos.stream()
                .filter(p -> p.getStatus() == Processo.Status.ATIVO)
                .count();

        Map<String, Long> porArea = new TreeMap<>();
        Map<String, Long> porStatus = new TreeMap<>();
        for (Processo p : processos) {
            porArea.merge(p.getAreaDireito().name(), 1L, Long::sum);
            porStatus.merge(p.getStatus().name(), 1L, Long::sum);
        }

        long contratosAtivos = contratoRepository.findAllByExcluidoEmIsNullOrderByDataInicioDesc().stream()
                .filter(c -> c.getStatus() == Contrato.Status.ATIVO)
                .count();

        long funcionariosAtivos = funcionarioRepository.findAllByExcluidoEmIsNullOrderByNomeCompletoAsc().stream()
                .filter(f -> f.getStatus() == FuncionarioStatus.ATIVO)
                .count();

        long prazosPendentes = prazoRepository.findAllByStatusOrderByDataLimiteAsc(ProcessoPrazo.Status.PENDENTE).size();
        long tarefasPendentes = tarefaRepository
                .findAllByStatusAndExcluidoEmIsNullOrderByDataPrevistaAscCriadoEmDesc(Tarefa.Status.PENDENTE).size();

        BigDecimal saldoBancario = contaBancariaRepository.findAllByAtivoTrueOrderByNomeAsc().stream()
                .map(ContaBancaria::getSaldoAtual)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal contasPagarAbertas = contaPagarRepository.findAllByExcluidoEmIsNullOrderByDataVencimentoAsc().stream()
                .filter(cp -> cp.getStatus() == ContaPagar.Status.PENDENTE
                        || cp.getStatus() == ContaPagar.Status.PARCIAL
                        || cp.getStatus() == ContaPagar.Status.ATRASADO)
                .map(ContaPagar::getSaldoEmAberto)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal contasReceberAbertas = contaReceberRepository.findAllByExcluidoEmIsNullOrderByDataVencimentoAsc().stream()
                .filter(cr -> cr.getStatus() == ContaReceber.Status.PENDENTE
                        || cr.getStatus() == ContaReceber.Status.PARCIAL
                        || cr.getStatus() == ContaReceber.Status.ATRASADO)
                .map(ContaReceber::getSaldoEmAberto)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        YearMonth mesAtual = YearMonth.now();
        YearMonth mesInicial = mesAtual.minusMonths(5);
        LocalDate dtInicio6m = mesInicial.atDay(1);
        LocalDate dtFim6m = mesAtual.atEndOfMonth();

        Map<YearMonth, BigDecimal[]> porMes = new LinkedHashMap<>();
        for (int i = 5; i >= 0; i--) {
            porMes.put(mesAtual.minusMonths(i), new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
        }

        List<MovimentacaoFinanceira> movs6m = movimentacaoRepository
                .findAllByDataMovimentacaoBetweenOrderByDataMovimentacaoDescCriadoEmDesc(dtInicio6m, dtFim6m);
        for (MovimentacaoFinanceira m : movs6m) {
            YearMonth ym = YearMonth.from(m.getDataMovimentacao());
            BigDecimal[] acc = porMes.get(ym);
            if (acc != null) {
                if (m.getTipo() == MovimentacaoFinanceira.Tipo.ENTRADA) {
                    acc[0] = acc[0].add(m.getValor());
                } else if (m.getTipo() == MovimentacaoFinanceira.Tipo.SAIDA) {
                    acc[1] = acc[1].add(m.getValor());
                }
            }
        }

        List<MesFluxoResumo> evolucao = new ArrayList<>();
        for (Map.Entry<YearMonth, BigDecimal[]> entry : porMes.entrySet()) {
            evolucao.add(new MesFluxoResumo(
                    entry.getKey().format(MES_FMT),
                    entry.getValue()[0],
                    entry.getValue()[1]
            ));
        }

        BigDecimal[] totaisMesAtual = porMes.get(mesAtual);
        return new DashboardGerencialResponse(
                clientesAtivos,
                processosAtivos,
                contratosAtivos,
                funcionariosAtivos,
                prazosPendentes,
                tarefasPendentes,
                saldoBancario,
                totaisMesAtual[0],
                totaisMesAtual[1],
                contasPagarAbertas,
                contasReceberAbertas,
                porArea,
                porStatus,
                evolucao
        );
    }
}
