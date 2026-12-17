package com.projetoadvogado.processos.dto;

import com.projetoadvogado.processos.domain.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class ProcessoDtos {

    private ProcessoDtos() {
    }

    public record ProcessoRequest(
            @NotBlank(message = "Numero CNJ e obrigatorio")
            @Size(max = 30)
            String numeroCnj,

            @NotBlank(message = "Titulo do processo e obrigatorio")
            @Size(max = 200)
            String titulo,

            @NotNull(message = "Cliente e obrigatorio")
            UUID clienteId,

            UUID contratoId,
            UUID advogadoResponsavelId,

            @NotNull(message = "Area do direito e obrigatoria")
            Processo.AreaDireito areaDireito,

            @Size(max = 80) String tribunal,
            @Size(max = 120) String varaOrgao,
            @Size(max = 100) String comarca,
            @Size(max = 2) String uf,
            @Size(max = 80) String faseAtual,
            Processo.Status status,
            @DecimalMin("0.00") BigDecimal valorCausa,
            Processo.RiscoPerda riscoPerda,
            LocalDate dataDistribuicao,
            Boolean segredoJustica,
            String observacoes
    ) {
    }

    public record ParteRequest(
            UUID clienteId,
            @NotBlank @Size(max = 200) String nome,
            @Size(max = 18) String cpfCnpj,
            @NotNull ProcessoParte.Papel papel,
            @Size(max = 200) String advogadoNome,
            @Size(max = 40) String advogadoOab,
            Boolean principal
    ) {
    }

    public record ParteResponse(
            UUID id,
            UUID clienteId,
            String nome,
            String cpfCnpj,
            ProcessoParte.Papel papel,
            String advogadoNome,
            String advogadoOab,
            boolean principal
    ) {
    }

    public record ResponsavelRequest(
            @NotNull(message = "Funcionario e obrigatorio") UUID funcionarioId,
            ProcessoResponsavel.Papel papel
    ) {
    }

    public record ResponsavelResponse(
            UUID id,
            UUID processoId,
            UUID funcionarioId,
            String funcionarioNome,
            ProcessoResponsavel.Papel papel
    ) {
    }

    public record DocumentoRequest(
            UUID andamentoId,
            @NotBlank @Size(max = 255) String nomeArquivo,
            @NotBlank @Size(max = 60) String tipoPeca,
            @NotBlank @Size(max = 500) String chaveArquivo,
            @Size(max = 120) String tipoConteudo,
            Long tamanhoEmBytes,
            Boolean visivelCliente
    ) {
    }

    public record DocumentoResponse(
            UUID id,
            UUID processoId,
            UUID andamentoId,
            String nomeArquivo,
            String tipoPeca,
            String chaveArquivo,
            String tipoConteudo,
            Long tamanhoEmBytes,
            boolean visivelCliente,
            Instant criadoEm
    ) {
    }

    public record AndamentoRequest(
            Instant dataAndamento,
            @NotBlank @Size(max = 200) String titulo,
            String descricao,
            ProcessoAndamento.Origem origem
    ) {
    }

    public record AndamentoResponse(
            UUID id,
            Instant dataAndamento,
            String titulo,
            String descricao,
            ProcessoAndamento.Origem origem,
            UUID criadoPorUsuarioId
    ) {
    }

    public record PrazoRequest(
            UUID responsavelId,
            @NotNull ProcessoPrazo.Tipo tipo,
            @NotBlank @Size(max = 200) String titulo,
            String descricao,
            Instant dataInicio,
            @NotNull(message = "Data limite e obrigatoria") Instant dataLimite,
            ProcessoPrazo.Prioridade prioridade
    ) {
    }

    public record PrazoResponse(
            UUID id,
            UUID processoId,
            String numeroCnj,
            String processoTitulo,
            UUID responsavelId,
            String responsavelNome,
            ProcessoPrazo.Tipo tipo,
            String titulo,
            String descricao,
            Instant dataInicio,
            Instant dataLimite,
            ProcessoPrazo.Prioridade prioridade,
            ProcessoPrazo.Status status
    ) {
    }

    public record ProcessoResponse(
            UUID id,
            String numeroCnj,
            String titulo,
            UUID clienteId,
            String clienteNome,
            UUID contratoId,
            UUID advogadoResponsavelId,
            String advogadoResponsavelNome,
            Processo.AreaDireito areaDireito,
            String tribunal,
            String varaOrgao,
            String comarca,
            String uf,
            String faseAtual,
            Processo.Status status,
            BigDecimal valorCausa,
            Processo.RiscoPerda riscoPerda,
            LocalDate dataDistribuicao,
            boolean segredoJustica,
            String observacoes,
            List<ParteResponse> partes,
            List<AndamentoResponse> andamentos,
            List<PrazoResponse> prazos
    ) {
    }
}
