package com.projetoadvogado.rh.dto;

import com.projetoadvogado.rh.domain.FuncionarioStatus;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

public final class RhDtos {

    private RhDtos() {
    }

    public record TipoVinculoRequest(
            @NotBlank @Size(max = 40) String codigo,
            @NotBlank @Size(max = 100) String nome,
            boolean geraFolhaClt,
            boolean exigeNf
    ) {
    }

    public record TipoVinculoResponse(
            UUID id,
            String codigo,
            String nome,
            boolean geraFolhaClt,
            boolean exigeNf,
            boolean ativo
    ) {
    }

    public record DepartamentoRequest(
            @NotBlank @Size(max = 120) String nome,
            @Size(max = 255) String descricao
    ) {
    }

    public record DepartamentoResponse(
            UUID id,
            String nome,
            String descricao,
            boolean ativo
    ) {
    }

    public record CargoRequest(
            @NotBlank @Size(max = 120) String nome,
            @Size(max = 40) String nivel,
            @Size(max = 255) String descricao
    ) {
    }

    public record CargoResponse(
            UUID id,
            String nome,
            String nivel,
            String descricao,
            boolean ativo
    ) {
    }

    public record FuncionarioRequest(
            @NotNull(message = "Tipo de vinculo e obrigatorio")
            UUID tipoVinculoId,

            UUID departamentoId,
            UUID cargoId,

            @NotBlank(message = "Nome completo e obrigatorio")
            @Size(max = 180)
            String nomeCompleto,

            @NotBlank(message = "CPF ou CNPJ e obrigatorio")
            @Size(min = 11, max = 18)
            String cpfCnpj,

            @Size(max = 30) String rg,
            LocalDate dataNascimento,
            @Size(max = 30) String oabNumero,
            @Size(max = 2) String oabUf,
            @Email @Size(max = 180) String emailPessoal,
            @Size(max = 30) String telefone,

            @NotNull(message = "Data de admissao e obrigatoria")
            LocalDate dataAdmissao,

            @DecimalMin("0.00")
            BigDecimal remuneracaoBase,

            @Min(1) @Max(31)
            Integer diaPagamento,

            Map<String, Object> dadosBancarios,
            String observacoes
    ) {
    }

    public record DesligamentoRequest(
            @NotNull(message = "Data de demissao e obrigatoria")
            LocalDate dataDemissao,
            String observacoes
    ) {
    }

    public record FuncionarioResponse(
            UUID id,
            String nomeCompleto,
            String cpfCnpj,
            String oabNumero,
            String oabUf,
            String emailPessoal,
            String telefone,
            LocalDate dataAdmissao,
            LocalDate dataDemissao,
            FuncionarioStatus status,
            BigDecimal remuneracaoBase,
            Integer diaPagamento,
            TipoVinculoResponse tipoVinculo,
            DepartamentoResponse departamento,
            CargoResponse cargo,
            Map<String, Object> dadosBancarios,
            String observacoes
    ) {
    }
}
