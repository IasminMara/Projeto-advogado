package com.projetoadvogado.iam.service;

import com.projetoadvogado.financeiro.domain.ContaPagar;
import com.projetoadvogado.financeiro.repository.ContaPagarRepository;
import com.projetoadvogado.iam.domain.Escritorio;
import com.projetoadvogado.iam.domain.Notificacao;
import com.projetoadvogado.iam.domain.Usuario;
import com.projetoadvogado.iam.repository.EscritorioRepository;
import com.projetoadvogado.iam.repository.NotificacaoRepository;
import com.projetoadvogado.iam.repository.UsuarioRepository;
import com.projetoadvogado.processos.domain.ProcessoPrazo;
import com.projetoadvogado.processos.repository.ProcessoPrazoRepository;
import com.projetoadvogado.shared.tenancy.TenantContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

/**
 * Rotina agendada (@Scheduled) que monitora prazos processuais fatais e contas a pagar
 * proximos do vencimento, gerando notificacoes idempotentes para cada escritorio ativo.
 */
@Service
public class AlertasAgendadosService {

    private static final Logger log = LoggerFactory.getLogger(AlertasAgendadosService.class);
    private static final List<ContaPagar.Status> STATUS_CONTA_ABERTA =
            List.of(ContaPagar.Status.PENDENTE, ContaPagar.Status.PARCIAL);

    public record ResultadoAlertas(int prazosEncontrados, int contasEncontradas, int notificacoesGeradas) {
    }

    private final EscritorioRepository escritorioRepository;
    private final UsuarioRepository usuarioRepository;
    private final ProcessoPrazoRepository prazoRepository;
    private final ContaPagarRepository contaPagarRepository;
    private final NotificacaoRepository notificacaoRepository;
    private final TransactionTemplate transactionTemplate;
    private final int antecedenciaDiasPadrao;

    public AlertasAgendadosService(
            EscritorioRepository escritorioRepository,
            UsuarioRepository usuarioRepository,
            ProcessoPrazoRepository prazoRepository,
            ContaPagarRepository contaPagarRepository,
            NotificacaoRepository notificacaoRepository,
            TransactionTemplate transactionTemplate,
            @Value("${app.alertas.antecedencia-dias:3}") int antecedenciaDiasPadrao
    ) {
        this.escritorioRepository = escritorioRepository;
        this.usuarioRepository = usuarioRepository;
        this.prazoRepository = prazoRepository;
        this.contaPagarRepository = contaPagarRepository;
        this.notificacaoRepository = notificacaoRepository;
        this.transactionTemplate = transactionTemplate;
        this.antecedenciaDiasPadrao = antecedenciaDiasPadrao;
    }

    @Scheduled(cron = "${app.alertas.cron:0 0 8 * * *}")
    public void executarRotinaDiaria() {
        List<Escritorio> ativos = escritorioRepository.findAllByExcluidoEmIsNullAndStatus("ATIVO");
        int totalNotificacoes = 0;
        for (Escritorio esc : ativos) {
            TenantContext.setCurrentTenant(esc.getId());
            try {
                ResultadoAlertas res = transactionTemplate.execute(
                        status -> processarAlertasTenantAtual(antecedenciaDiasPadrao));
                totalNotificacoes += res.notificacoesGeradas();
            } finally {
                TenantContext.clear();
            }
        }
        log.info("Rotina de alertas concluida para {} escritorio(s): {} notificacao(oes) gerada(s).",
                ativos.size(), totalNotificacoes);
    }

    @Transactional
    public ResultadoAlertas verificarAlertasDoEscritorioAtual(Integer diasAntecedencia) {
        int dias = (diasAntecedencia != null && diasAntecedencia >= 0)
                ? diasAntecedencia
                : antecedenciaDiasPadrao;
        return processarAlertasTenantAtual(dias);
    }

    private ResultadoAlertas processarAlertasTenantAtual(int diasAntecedencia) {
        List<Usuario> usuariosAtivos = usuarioRepository.findAllByExcluidoEmIsNullOrderByNomeAsc()
                .stream()
                .filter(u -> u.isAtivo() && !u.isClientePortal())
                .toList();
        if (usuariosAtivos.isEmpty()) {
            return new ResultadoAlertas(0, 0, 0);
        }

        Instant limitePrazos = Instant.now().plus(diasAntecedencia, ChronoUnit.DAYS);
        List<ProcessoPrazo> prazos = prazoRepository
                .findAllByStatusAndDataLimiteLessThanEqualAndExcluidoEmIsNullOrderByDataLimiteAsc(
                        ProcessoPrazo.Status.PENDENTE, limitePrazos);

        LocalDate limiteContas = LocalDate.now().plusDays(diasAntecedencia);
        List<ContaPagar> contas = contaPagarRepository
                .findAllByStatusInAndDataVencimentoLessThanEqualAndExcluidoEmIsNullOrderByDataVencimentoAsc(
                        STATUS_CONTA_ABERTA, limiteContas);

        int geradas = 0;
        for (ProcessoPrazo prazo : prazos) {
            String titulo = "Prazo proximo: " + prazo.getTitulo();
            String msg = "Processo " + prazo.getProcesso().getNumeroCnj()
                    + " (" + prazo.getTipo() + ") vence em " + prazo.getDataLimite() + ".";
            geradas += criarNotificacoesIdempotentes(usuariosAtivos, Notificacao.Tipo.PRAZO,
                    titulo, msg, "PROCESSO_PRAZO", prazo.getId());
        }

        for (ContaPagar cp : contas) {
            String titulo = "Conta a pagar vencendo: " + cp.getDescricao();
            String msg = "Valor em aberto R$ " + cp.getSaldoEmAberto()
                    + " com vencimento em " + cp.getDataVencimento() + ".";
            geradas += criarNotificacoesIdempotentes(usuariosAtivos, Notificacao.Tipo.FINANCEIRO,
                    titulo, msg, "CONTA_PAGAR", cp.getId());
        }

        return new ResultadoAlertas(prazos.size(), contas.size(), geradas);
    }

    private int criarNotificacoesIdempotentes(
            List<Usuario> usuarios,
            Notificacao.Tipo tipo,
            String titulo,
            String mensagem,
            String entidadeRef,
            UUID entidadeId
    ) {
        int criadas = 0;
        for (Usuario u : usuarios) {
            boolean jaExiste = notificacaoRepository
                    .existsByUsuarioIdAndEntidadeReferenciaAndEntidadeIdAndLidaFalseAndExcluidoEmIsNull(
                            u.getId(), entidadeRef, entidadeId);
            if (!jaExiste) {
                Notificacao n = new Notificacao();
                n.setUsuario(u);
                n.setTipo(tipo);
                n.setTitulo(titulo);
                n.setMensagem(mensagem);
                n.setEntidadeReferencia(entidadeRef);
                n.setEntidadeId(entidadeId);
                notificacaoRepository.save(n);
                criadas++;
            }
        }
        return criadas;
    }
}
