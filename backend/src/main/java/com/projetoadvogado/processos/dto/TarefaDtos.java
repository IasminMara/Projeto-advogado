package com.projetoadvogado.processos.dto;

import com.projetoadvogado.processos.domain.Tarefa;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class TarefaDtos {

    private TarefaDtos() {
    }

    public record TarefaRequest(
            UUID clienteId,
            UUID processoId,
            UUID responsavelId,
            @NotBlank(message = "Titulo da tarefa e obrigatorio")
            @Size(max = 200)
            String titulo,
            String descricao,
            Instant dataPrevista,
            Tarefa.Prioridade prioridade,
            Tarefa.Status status
    ) {
    }

    public record TarefaResponse(
            UUID id,
            UUID clienteId,
            String clienteNome,
            UUID processoId,
            String processoNumeroCnj,
            UUID responsavelId,
            String responsavelNome,
            String titulo,
            String descricao,
            Instant dataPrevista,
            Instant concluidaEm,
            Tarefa.Prioridade prioridade,
            Tarefa.Status status
    ) {
    }
}
