package com.projetoadvogado.rh.dto;

import com.projetoadvogado.rh.domain.FuncionarioOcorrenciaRh;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class RhAvancadoDtos {

    private RhAvancadoDtos() {
    }

    public record ReajusteSalarialRequest(
            UUID cargoId,
            @NotNull @DecimalMin("0.01") BigDecimal valorNovo,
            @NotNull LocalDate dataVigencia,
            @Size(max = 255) String motivo
    ) {
    }

    public record HistoricoRemuneracaoResponse(
            UUID id,
            UUID funcionarioId,
            UUID cargoId,
            String cargoNome,
            BigDecimal valorAnterior,
            BigDecimal valorNovo,
            LocalDate dataVigencia,
            String motivo,
            Instant createdAt
    ) {
    }

    public record OcorrenciaRhRequest(
            @NotNull FuncionarioOcorrenciaRh.Tipo tipo,
            @NotNull LocalDate dataInicio,
            LocalDate dataFim,
            @DecimalMin("0.00") BigDecimal valorImpacto,
            String observacoes
    ) {
    }

    public record OcorrenciaRhResponse(
            UUID id,
            UUID funcionarioId,
            String funcionarioNome,
            FuncionarioOcorrenciaRh.Tipo tipo,
            LocalDate dataInicio,
            LocalDate dataFim,
            BigDecimal valorImpacto,
            FuncionarioOcorrenciaRh.Status status,
            String observacoes
    ) {
    }

    public record GerarFolhaRequest(
            @NotNull(message = "Competencia (ex: 2026-12-01) e obrigatoria")
            LocalDate competencia,
            LocalDate dataVencimentoPadrao
    ) {
    }

    public record GerarFolhaResponse(
            LocalDate competencia,
            int contasGeradas,
            int ignoradasJaExistentes,
            BigDecimal valorTotalGerado,
            List<UUID> contasPagarIds
    ) {
    }
}
