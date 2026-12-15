package com.projetoadvogado.iam.dto;

import com.projetoadvogado.iam.domain.Notificacao;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class NotificacaoDtos {

    private NotificacaoDtos() {
    }

    public record NotificacaoRequest(
            UUID usuarioId,
            @NotNull Notificacao.Tipo tipo,
            @NotBlank @Size(max = 200) String titulo,
            @NotBlank String mensagem,
            @Size(max = 60) String entidadeReferencia,
            UUID entidadeId
    ) {
    }

    public record NotificacaoResponse(
            UUID id,
            UUID usuarioId,
            Notificacao.Tipo tipo,
            String titulo,
            String mensagem,
            String entidadeReferencia,
            UUID entidadeId,
            boolean lida,
            Instant lidaEm,
            Instant criadoEm
    ) {
    }
}
