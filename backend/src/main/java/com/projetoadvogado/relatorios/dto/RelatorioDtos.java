package com.projetoadvogado.relatorios.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public final class RelatorioDtos {

    private RelatorioDtos() {
    }

    public record MesFluxoResumo(
            String mes,
            BigDecimal entradas,
            BigDecimal saidas
    ) {
    }

    public record DashboardGerencialResponse(
            long totalClientesAtivos,
            long totalProcessosAtivos,
            long totalContratosAtivos,
            long totalFuncionariosAtivos,
            long totalPrazosPendentes,
            long totalTarefasPendentes,
            BigDecimal saldoContasBancarias,
            BigDecimal totalEntradasMes,
            BigDecimal totalSaidasMes,
            BigDecimal totalContasPagarAbertas,
            BigDecimal totalContasReceberAbertas,
            Map<String, Long> processosPorArea,
            Map<String, Long> processosPorStatus,
            List<MesFluxoResumo> evolucaoMensal
    ) {
    }
}
