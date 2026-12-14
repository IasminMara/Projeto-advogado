package com.projetoadvogado.clientes.dto;

import com.projetoadvogado.clientes.domain.Cliente;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Map;
import java.util.UUID;

public final class ClienteDtos {

    private ClienteDtos() {
    }

    public record ClienteRequest(
            @NotNull(message = "Tipo de pessoa (PF ou PJ) e obrigatorio")
            Cliente.TipoPessoa tipoPessoa,

            @NotBlank(message = "Nome ou razao social e obrigatorio")
            @Size(max = 200)
            String nomeRazaoSocial,

            @Size(max = 200)
            String nomeFantasia,

            @NotBlank(message = "CPF ou CNPJ e obrigatorio")
            @Size(min = 11, max = 18)
            String cpfCnpj,

            @Email @Size(max = 180)
            String email,

            @Size(max = 30)
            String telefone,

            Map<String, Object> endereco,
            UUID responsavelId,
            Cliente.Status status,
            String observacoes
    ) {
    }

    public record ClienteResponse(
            UUID id,
            Cliente.TipoPessoa tipoPessoa,
            String nomeRazaoSocial,
            String nomeFantasia,
            String cpfCnpj,
            String email,
            String telefone,
            Map<String, Object> endereco,
            UUID responsavelId,
            String responsavelNome,
            Cliente.Status status,
            String observacoes
    ) {
    }
}
