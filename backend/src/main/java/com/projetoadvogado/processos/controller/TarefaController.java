package com.projetoadvogado.processos.controller;

import com.projetoadvogado.processos.domain.Tarefa;
import com.projetoadvogado.processos.dto.TarefaDtos.TarefaRequest;
import com.projetoadvogado.processos.dto.TarefaDtos.TarefaResponse;
import com.projetoadvogado.processos.service.TarefaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tarefas")
@Tag(name = "Tarefas", description = "Agenda interna de tarefas e diligencias (com ou sem processo/cliente vinculado)")
public class TarefaController {

    private final TarefaService tarefaService;

    public TarefaController(TarefaService tarefaService) {
        this.tarefaService = tarefaService;
    }

    @GetMapping
    @Operation(summary = "Listar tarefas do escritorio (filtros opcionais por status ou responsavelId)")
    public List<TarefaResponse> listar(
            @RequestParam(required = false) Tarefa.Status status,
            @RequestParam(required = false) UUID responsavelId
    ) {
        return tarefaService.listar(status, responsavelId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar tarefa por ID")
    public TarefaResponse buscarPorId(@PathVariable UUID id) {
        return tarefaService.buscarPorId(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Criar nova tarefa")
    public TarefaResponse criar(@Valid @RequestBody TarefaRequest request) {
        return tarefaService.criar(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar tarefa")
    public TarefaResponse atualizar(@PathVariable UUID id, @Valid @RequestBody TarefaRequest request) {
        return tarefaService.atualizar(id, request);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Alterar status da tarefa (PENDENTE, EM_ANDAMENTO, CONCLUIDA, CANCELADA)")
    public TarefaResponse alterarStatus(@PathVariable UUID id, @RequestParam Tarefa.Status status) {
        return tarefaService.alterarStatus(id, status);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Cancelar/remover tarefa (soft delete)")
    public void remover(@PathVariable UUID id) {
        tarefaService.remover(id);
    }
}
