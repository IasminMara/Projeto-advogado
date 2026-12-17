package com.projetoadvogado.contratos.dto;

import com.projetoadvogado.contratos.domain.Contrato;
import com.projetoadvogado.contratos.domain.ContratoParcela;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class ContratoDtos {

    private ContratoDtos() {
    }

    public record ContratoRequest(
            @NotBlank(message = "Numero do contrato e obrigatorio")
            @Size(max = 60)
            String numeroContrato,

            @NotNull(message = "Tipo de contrato e obrigatorio")
            Contrato.TipoContrato tipoContrato,

            UUID clienteId,
            UUID fornecedorId,
            UUID funcionarioId,

            @NotBlank(message = "Titulo do contrato e obrigatorio")
            @Size(max = 200)
            String titulo,

            String objeto,

            @NotNull(message = "Modalidade de cobranca e obrigatoria")
            Contrato.ModalidadeCobranca modalidadeCobranca,

            @DecimalMin("0.00")
            BigDecimal valorTotal,

            @DecimalMin("0.00") @DecimalMax("100.00")
            BigDecimal percentualExito,

            @NotNull(message = "Data de inicio e obrigatoria")
            LocalDate dataInicio,

            LocalDate dataFim,
            Boolean renovacaoAutomatica,
            Contrato.Status status,
            String observacoes
    ) {
    }

    public record GerarParcelasRequest(
            @NotNull @Min(1) @Max(120)
            Integer quantidadeParcelas,

            @NotNull(message = "Data do primeiro vencimento e obrigatoria")
            LocalDate primeiroVencimento
    ) {
    }

    public record ParcelaResponse(
            UUID id,
            Integer numeroParcela,
            LocalDate dataVencimento,
            BigDecimal valor,
            ContratoParcela.Status status
    ) {
    }

    public record ContratoResponse(
            UUID id,
            String numeroContrato,
            Contrato.TipoContrato tipoContrato,
            UUID clienteId,
            String clienteNome,
            UUID fornecedorId,
            String fornecedorNome,
            UUID funcionarioId,
            String funcionarioNome,
            String titulo,
            String objeto,
            Contrato.ModalidadeCobranca modalidadeCobranca,
            BigDecimal valorTotal,
            BigDecimal percentualExito,
            LocalDate dataInicio,
            LocalDate dataFim,
            Boolean renovacaoAutomatica,
            Contrato.Status status,
            String chaveDocumento,
            String observacoes,
            List<ParcelaResponse> parcelas
    ) {
    }
}
