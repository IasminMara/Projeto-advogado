package com.projetoadvogado.iam.dto;

import com.projetoadvogado.iam.domain.UsuarioPermissaoOverride;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class IamDtos {

    private IamDtos() {
    }

    public record PermissaoResponse(
            UUID id,
            String codigo,
            String modulo,
            String recurso,
            String acao,
            String descricao
    ) {
    }

    public record GrupoRequest(
            @NotBlank(message = "Nome do grupo e obrigatorio")
            @Size(max = 100)
            String nome,

            @Size(max = 255)
            String descricao,

            Boolean ativo,

            Set<String> codigosPermissoes
    ) {
    }

    public record GrupoResponse(
            UUID id,
            String nome,
            String descricao,
            boolean sistemaPadrao,
            boolean ativo,
            List<String> permissoes
    ) {
    }

    public record UsuarioCreateRequest(
            @NotBlank(message = "Nome e obrigatorio")
            @Size(max = 150)
            String nome,

            @NotBlank(message = "E-mail e obrigatorio")
            @Email(message = "E-mail invalido")
            String email,

            @NotBlank(message = "Senha e obrigatoria")
            @Size(min = 6, max = 100)
            String senha,

            UUID funcionarioId,

            Set<UUID> grupoIds
    ) {
    }

    public record UsuarioUpdateRequest(
            @Size(max = 150)
            String nome,

            UUID funcionarioId,

            Boolean ativo,

            Set<UUID> grupoIds
    ) {
    }

    public record PermissaoOverrideRequest(
            @NotBlank(message = "Codigo da permissao e obrigatorio")
            String codigoPermissao,

            @NotNull(message = "Efeito (PERMITIR ou NEGAR) e obrigatorio")
            UsuarioPermissaoOverride.Efeito efeito
    ) {
    }

    public record UsuarioResponse(
            UUID id,
            UUID funcionarioId,
            String nome,
            String email,
            boolean ativo,
            Instant ultimoAcesso,
            List<String> grupos,
            List<String> permissoesEfetivas
    ) {
    }
}
