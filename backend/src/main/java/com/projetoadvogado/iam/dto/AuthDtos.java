package com.projetoadvogado.iam.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterEscritorioRequest(
            @NotBlank(message = "Razao social e obrigatoria")
            @Size(max = 200)
            String razaoSocial,

            @Size(max = 200)
            String nomeFantasia,

            @NotBlank(message = "CNPJ e obrigatorio")
            @Size(min = 14, max = 18, message = "CNPJ deve ter entre 14 e 18 caracteres")
            String cnpj,

            @Size(max = 40)
            String oabSociedade,

            @NotBlank(message = "Nome do socio administrador e obrigatorio")
            @Size(max = 150)
            String adminNome,

            @NotBlank(message = "E-mail do administrador e obrigatorio")
            @Email(message = "E-mail invalido")
            String adminEmail,

            @NotBlank(message = "Senha e obrigatoria")
            @Size(min = 6, max = 100, message = "Senha deve ter no minimo 6 caracteres")
            String adminSenha
    ) {
    }

    public record LoginRequest(
            @NotBlank(message = "E-mail e obrigatorio")
            @Email(message = "E-mail invalido")
            String email,

            @NotBlank(message = "Senha e obrigatoria")
            String senha,

            @Size(max = 18)
            String cnpj
    ) {
    }

    public record EscritorioResumo(
            UUID id,
            String razaoSocial,
            String nomeFantasia,
            String cnpj,
            String plano
    ) {
    }

    public record RefreshTokenRequest(
            @NotBlank(message = "Refresh token e obrigatorio")
            String refreshToken,

            @Size(max = 200)
            String dispositivo
    ) {
    }

    public record ExcluirMinhaContaRequest(
            @NotBlank(message = "Senha atual e obrigatoria para confirmar a exclusao da conta")
            String senhaAtual,

            @Size(max = 500)
            String motivo
    ) {
    }

    public record EncerrarEscritorioRequest(
            @NotBlank(message = "Senha atual e obrigatoria")
            String senhaAtual,

            @NotBlank(message = "Confirmacao do CNPJ do escritorio e obrigatoria")
            @Size(min = 14, max = 18)
            String cnpjConfirmacao,

            @Size(max = 500)
            String motivo
    ) {
    }

    public record AlterarSenhaRequest(
            @NotBlank(message = "Senha atual e obrigatoria")
            String senhaAtual,

            @NotBlank(message = "Nova senha e obrigatoria")
            @Size(min = 6, max = 100, message = "Nova senha deve ter entre 6 e 100 caracteres")
            String novaSenha
    ) {
    }

    public record EsqueciSenhaRequest(
            @NotBlank(message = "E-mail e obrigatorio")
            @Email(message = "E-mail invalido")
            String email,

            @Size(max = 18)
            String cnpj
    ) {
    }

    public record RedefinirSenhaRequest(
            @NotBlank(message = "Codigo de recuperacao e obrigatorio")
            @Size(min = 6, max = 64)
            String codigo,

            @NotBlank(message = "Nova senha e obrigatoria")
            @Size(min = 6, max = 100, message = "Nova senha deve ter entre 6 e 100 caracteres")
            String novaSenha
    ) {
    }

    public record MensagemResponse(String mensagem) {
    }

    public record AuthResponse(
            String accessToken,
            String refreshToken,
            String tokenType,
            long expiresInSeconds,
            UUID usuarioId,
            String nome,
            String email,
            String tipoAcesso,
            UUID clienteId,
            EscritorioResumo escritorio,
            List<String> grupos,
            List<String> permissions
    ) {
    }

    public record MeResponse(
            UUID usuarioId,
            String nome,
            String email,
            UUID funcionarioId,
            UUID clienteId,
            String tipoAcesso,
            EscritorioResumo escritorio,
            List<String> grupos,
            List<String> permissions
    ) {
    }
}
