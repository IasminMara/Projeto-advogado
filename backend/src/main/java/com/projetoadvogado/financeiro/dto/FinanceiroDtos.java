package com.projetoadvogado.financeiro.dto;

import com.projetoadvogado.financeiro.domain.*;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class FinanceiroDtos {

    private FinanceiroDtos() {
    }

    public record FornecedorRequest(
            @NotBlank @Size(max = 200) String razaoSocial,
            @Size(max = 200) String nomeFantasia,
            @NotBlank @Size(min = 11, max = 18) String cpfCnpj,
            @Email @Size(max = 180) String email,
            @Size(max = 30) String telefone,
            Map<String, Object> dadosBancarios
    ) {
    }

    public record FornecedorResponse(
            UUID id, String razaoSocial, String nomeFantasia, String cpfCnpj,
            String email, String telefone, boolean ativo
    ) {
    }

    public record ContaBancariaRequest(
            @NotBlank @Size(max = 120) String nome,
            @Size(max = 20) String bancoCodigo,
            @Size(max = 20) String agencia,
            @Size(max = 40) String numeroConta,
            ContaBancaria.Tipo tipo,
            BigDecimal saldoInicial
    ) {
    }

    public record ContaBancariaResponse(
            UUID id, String nome, String bancoCodigo, String agencia, String numeroConta,
            ContaBancaria.Tipo tipo, BigDecimal saldoInicial, BigDecimal saldoAtual, boolean ativo
    ) {
    }

    public record CategoriaRequest(
            UUID categoriaPaiId,
            @NotBlank @Size(max = 30) String codigo,
            @NotBlank @Size(max = 120) String nome,
            @NotNull CategoriaFinanceira.Tipo tipo
    ) {
    }

    public record CategoriaResponse(
            UUID id, String codigo, String nome, CategoriaFinanceira.Tipo tipo, boolean ativo
    ) {
    }

    public record CentroCustoRequest(
            @NotBlank @Size(max = 30) String codigo,
            @NotBlank @Size(max = 120) String nome
    ) {
    }

    public record CentroCustoResponse(UUID id, String codigo, String nome, boolean ativo) {
    }

    public record ContaPagarRequest(
            UUID fornecedorId,
            UUID funcionarioId,
            UUID contratoId,
            @NotNull(message = "Categoria e obrigatoria") UUID categoriaId,
            UUID centroCustoId,
            @NotBlank @Size(max = 255) String descricao,
            @Size(max = 80) String numeroDocumento,
            @NotNull @DecimalMin("0.01") BigDecimal valorOriginal,
            LocalDate dataEmissao,
            LocalDate dataCompetencia,
            @NotNull(message = "Data de vencimento e obrigatoria") LocalDate dataVencimento,
            BaseTituloFinanceiro.FormaPagamento formaPagamento,
            @Size(max = 500) String chaveComprovante,
            String observacoes
    ) {
    }

    public record BaixaContaPagarRequest(
            @NotNull(message = "Conta bancaria e obrigatoria") UUID contaBancariaId,
            @NotNull(message = "Data de pagamento e obrigatoria") LocalDate dataPagamento,
            @NotNull @DecimalMin("0.01") BigDecimal valorPago,
            @DecimalMin("0.00") BigDecimal jurosMulta,
            @DecimalMin("0.00") BigDecimal desconto,
            BaseTituloFinanceiro.FormaPagamento formaPagamento,
            @Size(max = 500) String chaveComprovante
    ) {
    }

    public record ContaPagarResponse(
            UUID id,
            String descricao,
            String numeroDocumento,
            UUID fornecedorId,
            String fornecedorNome,
            UUID funcionarioId,
            String funcionarioNome,
            UUID categoriaId,
            String categoriaNome,
            BigDecimal valorOriginal,
            BigDecimal jurosMulta,
            BigDecimal desconto,
            BigDecimal valorPago,
            BigDecimal saldoEmAberto,
            LocalDate dataEmissao,
            LocalDate dataCompetencia,
            LocalDate dataVencimento,
            LocalDate dataPagamento,
            BaseTituloFinanceiro.FormaPagamento formaPagamento,
            String chaveComprovante,
            ContaPagar.Status status,
            String observacoes
    ) {
    }

    public record ContaReceberRequest(
            UUID clienteId,
            UUID contratoId,
            @NotNull(message = "Categoria e obrigatoria") UUID categoriaId,
            UUID centroCustoId,
            @NotBlank @Size(max = 255) String descricao,
            @Size(max = 80) String numeroDocumento,
            @NotNull @DecimalMin("0.01") BigDecimal valorOriginal,
            LocalDate dataEmissao,
            LocalDate dataCompetencia,
            @NotNull(message = "Data de vencimento e obrigatoria") LocalDate dataVencimento,
            BaseTituloFinanceiro.FormaPagamento formaPagamento,
            @Size(max = 500) String chaveComprovante,
            String observacoes
    ) {
    }

    public record BaixaContaReceberRequest(
            @NotNull(message = "Conta bancaria e obrigatoria") UUID contaBancariaId,
            @NotNull(message = "Data de recebimento e obrigatoria") LocalDate dataRecebimento,
            @NotNull @DecimalMin("0.01") BigDecimal valorRecebido,
            BaseTituloFinanceiro.FormaPagamento formaPagamento,
            @Size(max = 500) String chaveComprovante
    ) {
    }

    public record ContaReceberResponse(
            UUID id,
            String descricao,
            String numeroDocumento,
            UUID clienteId,
            String clienteNome,
            UUID categoriaId,
            String categoriaNome,
            BigDecimal valorOriginal,
            BigDecimal valorRecebido,
            BigDecimal saldoEmAberto,
            LocalDate dataEmissao,
            LocalDate dataCompetencia,
            LocalDate dataVencimento,
            LocalDate dataRecebimento,
            BaseTituloFinanceiro.FormaPagamento formaPagamento,
            String chaveComprovante,
            ContaReceber.Status status,
            String observacoes
    ) {
    }

    public record MovimentacaoResponse(
            UUID id,
            UUID contaBancariaId,
            String contaBancariaNome,
            String categoriaNome,
            MovimentacaoFinanceira.Tipo tipo,
            LocalDate dataMovimentacao,
            LocalDate dataCompetencia,
            BigDecimal valor,
            String descricao,
            boolean conciliado
    ) {
    }

    public record FluxoCaixaDiaItem(
            LocalDate data,
            BigDecimal entradasRealizadas,
            BigDecimal saidasRealizadas,
            BigDecimal entradasPrevistas,
            BigDecimal saidasPrevistas,
            BigDecimal saldoLiquidoDia
    ) {
    }

    public record FluxoCaixaResumoResponse(
            LocalDate dataInicio,
            LocalDate dataFim,
            BigDecimal saldoAtualContas,
            BigDecimal totalEntradasRealizadas,
            BigDecimal totalSaidasRealizadas,
            BigDecimal saldoRealizadoPeriodo,
            BigDecimal totalAReceberPrevisto,
            BigDecimal totalAPagarPrevisto,
            BigDecimal saldoProjetadoFinal,
            List<FluxoCaixaDiaItem> linhaDoTempo
    ) {
    }
}
