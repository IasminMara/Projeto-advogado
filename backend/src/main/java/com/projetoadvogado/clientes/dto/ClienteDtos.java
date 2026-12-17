package com.projetoadvogado.clientes.dto;

import com.projetoadvogado.clientes.domain.Cliente;
import com.projetoadvogado.clientes.domain.ClienteContato;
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

            @Size(max = 40)
            String rgIe,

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
            String rgIe,
            String email,
            String telefone,
            Map<String, Object> endereco,
            UUID responsavelId,
            String responsavelNome,
            Cliente.Status status,
            String observacoes
    ) {
    }

    public record ContatoRequest(
            @NotBlank(message = "Nome do contato e obrigatorio")
            @Size(max = 180)
            String nome,

            ClienteContato.CargoFuncao cargoFuncao,
            @Email @Size(max = 180) String email,
            @Size(max = 30) String telefone,
            @Size(max = 30) String whatsapp,
            Boolean principal
    ) {
    }

    public record ContatoResponse(
            UUID id,
            UUID clienteId,
            String nome,
            ClienteContato.CargoFuncao cargoFuncao,
            String email,
            String telefone,
            String whatsapp,
            boolean principal
    ) {
    }

    public record LiberarAcessoPortalRequest(
            @Email(message = "E-mail invalido") @Size(max = 180)
            String email,

            @NotBlank(message = "Senha inicial e obrigatoria")
            @Size(min = 6, max = 100, message = "Senha deve ter entre 6 e 100 caracteres")
            String senhaInicial
    ) {
    }

    public record AcessoPortalResponse(
            UUID usuarioId,
            UUID clienteId,
            String nome,
            String email,
            boolean ativo
    ) {
    }
}
