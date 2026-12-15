package com.projetoadvogado.rh.service;

import com.projetoadvogado.financeiro.domain.CategoriaFinanceira;
import com.projetoadvogado.financeiro.domain.ContaPagar;
import com.projetoadvogado.financeiro.repository.CategoriaFinanceiraRepository;
import com.projetoadvogado.financeiro.repository.ContaPagarRepository;
import com.projetoadvogado.financeiro.service.FinanceiroSeedService;
import com.projetoadvogado.rh.domain.*;
import com.projetoadvogado.rh.dto.RhAvancadoDtos.*;
import com.projetoadvogado.rh.repository.*;
import com.projetoadvogado.shared.audit.AuditService;
import com.projetoadvogado.shared.exception.BusinessException;
import com.projetoadvogado.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

@Service
public class RhAvancadoService {

    private final FuncionarioRepository funcionarioRepository;
    private final CargoRepository cargoRepository;
    private final FuncionarioHistoricoRemuneracaoRepository historicoRepository;
    private final FuncionarioOcorrenciaRhRepository ocorrenciaRepository;
    private final ContaPagarRepository contaPagarRepository;
    private final CategoriaFinanceiraRepository categoriaRepository;
    private final FinanceiroSeedService financeiroSeedService;
    private final AuditService auditService;

    public RhAvancadoService(
            FuncionarioRepository funcionarioRepository,
            CargoRepository cargoRepository,
            FuncionarioHistoricoRemuneracaoRepository historicoRepository,
            FuncionarioOcorrenciaRhRepository ocorrenciaRepository,
            ContaPagarRepository contaPagarRepository,
            CategoriaFinanceiraRepository categoriaRepository,
            FinanceiroSeedService financeiroSeedService,
            AuditService auditService
    ) {
        this.funcionarioRepository = funcionarioRepository;
        this.cargoRepository = cargoRepository;
        this.historicoRepository = historicoRepository;
        this.ocorrenciaRepository = ocorrenciaRepository;
        this.contaPagarRepository = contaPagarRepository;
        this.categoriaRepository = categoriaRepository;
        this.financeiroSeedService = financeiroSeedService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<HistoricoRemuneracaoResponse> listarHistoricoRemuneracao(UUID funcionarioId) {
        requireFuncionario(funcionarioId);
        return historicoRepository.findAllByFuncionarioIdOrderByDataVigenciaDescCriadoEmDesc(funcionarioId).stream()
                .map(this::toHistoricoResponse)
                .toList();
    }

    @Transactional
    public HistoricoRemuneracaoResponse registrarReajuste(UUID funcionarioId, ReajusteSalarialRequest req) {
        Funcionario func = requireFuncionario(funcionarioId);
        Cargo novoCargo = req.cargoId() != null
                ? cargoRepository.findById(req.cargoId())
                .orElseThrow(() -> new ResourceNotFoundException("Cargo nao encontrado."))
                : func.getCargo();

        BigDecimal anterior = func.getRemuneracaoBase();
        FuncionarioHistoricoRemuneracao hist = new FuncionarioHistoricoRemuneracao();
        hist.setFuncionario(func);
        hist.setCargo(novoCargo);
        hist.setValorAnterior(anterior);
        hist.setValorNovo(req.valorNovo());
        hist.setDataVigencia(req.dataVigencia());
        hist.setMotivo(req.motivo());
        FuncionarioHistoricoRemuneracao salvo = historicoRepository.save(hist);

        func.setRemuneracaoBase(req.valorNovo());
        func.setCargo(novoCargo);
        funcionarioRepository.save(func);

        auditService.registrar(
                "FUNCIONARIO",
                func.getId(),
                "REAJUSTE_SALARIAL",
                Map.of("remuneracaoBase", anterior),
                Map.of("remuneracaoBase", req.valorNovo(), "motivo", req.motivo() != null ? req.motivo() : "")
        );

        return toHistoricoResponse(salvo);
    }

    @Transactional(readOnly = true)
    public List<OcorrenciaRhResponse> listarOcorrencias(UUID funcionarioId) {
        requireFuncionario(funcionarioId);
        return ocorrenciaRepository.findAllByFuncionarioIdOrderByDataInicioDesc(funcionarioId).stream()
                .map(this::toOcorrenciaResponse)
                .toList();
    }

    @Transactional
    public OcorrenciaRhResponse criarOcorrencia(UUID funcionarioId, OcorrenciaRhRequest req) {
        Funcionario func = requireFuncionario(funcionarioId);
        if (req.dataFim() != null && req.dataFim().isBefore(req.dataInicio())) {
            throw new BusinessException("Data fim da ocorrencia nao pode ser anterior a data inicio.");
        }

        FuncionarioOcorrenciaRh oc = new FuncionarioOcorrenciaRh();
        oc.setFuncionario(func);
        oc.setTipo(req.tipo());
        oc.setDataInicio(req.dataInicio());
        oc.setDataFim(req.dataFim());
        oc.setValorImpacto(req.valorImpacto());
        oc.setStatus(FuncionarioOcorrenciaRh.Status.REGISTRADA);
        oc.setObservacoes(req.observacoes());
        return toOcorrenciaResponse(ocorrenciaRepository.save(oc));
    }

    @Transactional
    public OcorrenciaRhResponse atualizarStatusOcorrencia(UUID ocorrenciaId, FuncionarioOcorrenciaRh.Status novoStatus) {
        FuncionarioOcorrenciaRh oc = ocorrenciaRepository.findById(ocorrenciaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ocorrencia de RH nao encontrada."));
        oc.setStatus(novoStatus);

        Funcionario func = oc.getFuncionario();
        if (novoStatus == FuncionarioOcorrenciaRh.Status.APROVADA) {
            if (oc.getTipo() == FuncionarioOcorrenciaRh.Tipo.FERIAS) {
                func.setStatus(FuncionarioStatus.FERIAS);
                funcionarioRepository.save(func);
            } else if (oc.getTipo() == FuncionarioOcorrenciaRh.Tipo.AFASTAMENTO) {
                func.setStatus(FuncionarioStatus.AFASTADO);
                funcionarioRepository.save(func);
            }
        } else if (novoStatus == FuncionarioOcorrenciaRh.Status.CONCLUIDA
                && (func.getStatus() == FuncionarioStatus.FERIAS || func.getStatus() == FuncionarioStatus.AFASTADO)) {
            func.setStatus(FuncionarioStatus.ATIVO);
            funcionarioRepository.save(func);
        }

        return toOcorrenciaResponse(ocorrenciaRepository.save(oc));
    }

    /**
     * Integracao RH -> Financeiro:
     * gera Contas a Pagar para todos os funcionarios ativos (CLT e Terceiros PJ) na competencia informada,
     * somando eventuais ocorrencias de BONUS do mes, de forma idempotente (nao duplica se rodar 2x).
     */
    @Transactional
    public GerarFolhaResponse gerarContasPagarFolha(GerarFolhaRequest req) {
        financeiroSeedService.seedDefaults();

        YearMonth ym = YearMonth.from(req.competencia());
        LocalDate compInicio = ym.atDay(1);
        LocalDate compFim = ym.atEndOfMonth();
        LocalDate vencPadrao = req.dataVencimentoPadrao() != null
                ? req.dataVencimentoPadrao()
                : ym.plusMonths(1).atDay(5);

        CategoriaFinanceira catClt = categoriaRepository.findByCodigoIgnoreCase("2.01")
                .orElseThrow(() -> new BusinessException("Categoria 2.01 (Folha de Pagamento / CLT) nao encontrada."));
        CategoriaFinanceira catPj = categoriaRepository.findByCodigoIgnoreCase("2.02")
                .orElseThrow(() -> new BusinessException("Categoria 2.02 (Prestadores PJ / Terceiros) nao encontrada."));

        List<Funcionario> ativos = funcionarioRepository
                .findAllByStatusAndExcluidoEmIsNullOrderByNomeCompletoAsc(FuncionarioStatus.ATIVO);

        int geradas = 0;
        int ignoradas = 0;
        BigDecimal total = BigDecimal.ZERO;
        List<UUID> idsGerados = new ArrayList<>();

        for (Funcionario f : ativos) {
            if (f.getRemuneracaoBase() == null || f.getRemuneracaoBase().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            if (contaPagarRepository.existsByFuncionarioIdAndDataCompetenciaAndExcluidoEmIsNull(f.getId(), compInicio)) {
                ignoradas++;
                continue;
            }

            BigDecimal bonus = ocorrenciaRepository
                    .findAllByFuncionarioIdAndTipoAndStatusNotAndDataInicioBetween(
                            f.getId(),
                            FuncionarioOcorrenciaRh.Tipo.BONUS,
                            FuncionarioOcorrenciaRh.Status.CANCELADA,
                            compInicio,
                            compFim
                    )
                    .stream()
                    .map(FuncionarioOcorrenciaRh::getValorImpacto)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal valorPagar = f.getRemuneracaoBase().add(bonus);
            LocalDate vencimento = calcularVencimento(f.getDiaPagamento(), vencPadrao);

            ContaPagar cp = new ContaPagar();
            cp.setFuncionario(f);
            cp.setCategoria(f.getTipoVinculo().isGeraFolhaClt() ? catClt : catPj);
            cp.setDescricao("Folha " + ym + " - " + f.getNomeCompleto() + " (" + f.getTipoVinculo().getCodigo() + ")");
            cp.setValorOriginal(valorPagar);
            cp.setDataEmissao(LocalDate.now());
            cp.setDataCompetencia(compInicio);
            cp.setDataVencimento(vencimento);
            cp.setStatus(ContaPagar.Status.PENDENTE);

            ContaPagar salva = contaPagarRepository.save(cp);
            idsGerados.add(salva.getId());
            total = total.add(valorPagar);
            geradas++;
        }

        auditService.registrar(
                "FOLHA_PAGAMENTO",
                null,
                "GERAR_CONTAS_PAGAR",
                null,
                Map.of("competencia", ym.toString(), "contasGeradas", geradas, "valorTotal", total)
        );

        return new GerarFolhaResponse(compInicio, geradas, ignoradas, total, idsGerados);
    }

    private LocalDate calcularVencimento(Integer diaPagamento, LocalDate vencPadrao) {
        if (diaPagamento == null) {
            return vencPadrao;
        }
        YearMonth mesVenc = YearMonth.from(vencPadrao);
        int dia = Math.min(diaPagamento, mesVenc.lengthOfMonth());
        return mesVenc.atDay(dia);
    }

    private Funcionario requireFuncionario(UUID id) {
        return funcionarioRepository.findByIdAndExcluidoEmIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Funcionario nao encontrado."));
    }

    private HistoricoRemuneracaoResponse toHistoricoResponse(FuncionarioHistoricoRemuneracao h) {
        return new HistoricoRemuneracaoResponse(
                h.getId(),
                h.getFuncionario().getId(),
                h.getCargo() != null ? h.getCargo().getId() : null,
                h.getCargo() != null ? h.getCargo().getNome() : null,
                h.getValorAnterior(),
                h.getValorNovo(),
                h.getDataVigencia(),
                h.getMotivo(),
                h.getCriadoEm()
        );
    }

    private OcorrenciaRhResponse toOcorrenciaResponse(FuncionarioOcorrenciaRh o) {
        return new OcorrenciaRhResponse(
                o.getId(),
                o.getFuncionario().getId(),
                o.getFuncionario().getNomeCompleto(),
                o.getTipo(),
                o.getDataInicio(),
                o.getDataFim(),
                o.getValorImpacto(),
                o.getStatus(),
                o.getObservacoes()
        );
    }
}
