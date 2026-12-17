package com.projetoadvogado.iam.controller;

import com.projetoadvogado.iam.dto.NotificacaoDtos.NotificacaoRequest;
import com.projetoadvogado.iam.dto.NotificacaoDtos.NotificacaoResponse;
import com.projetoadvogado.iam.service.AlertasAgendadosService;
import com.projetoadvogado.iam.service.AlertasAgendadosService.ResultadoAlertas;
import com.projetoadvogado.iam.service.NotificacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notificacoes")
@Tag(name = "Notificacoes", description = "Central de alertas e avisos do usuario (prazos, financeiro, tarefas e sistema)")
public class NotificacaoController {

    private final NotificacaoService notificacaoService;
    private final AlertasAgendadosService alertasService;

    public NotificacaoController(NotificacaoService notificacaoService, AlertasAgendadosService alertasService) {
        this.notificacaoService = notificacaoService;
        this.alertasService = alertasService;
    }

    @GetMapping
    @Operation(summary = "Listar notificacoes do usuario autenticado (opcionalmente apenas nao lidas)")
    public List<NotificacaoResponse> listar(@RequestParam(defaultValue = "false") boolean apenasNaoLidas) {
        return notificacaoService.listarMinhas(apenasNaoLidas);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Criar notificacao para um usuario do escritorio")
    public NotificacaoResponse criar(@Valid @RequestBody NotificacaoRequest request) {
        return notificacaoService.criar(request);
    }

    @PatchMapping("/{id}/ler")
    @Operation(summary = "Marcar notificacao como lida")
    public NotificacaoResponse marcarComoLida(@PathVariable UUID id) {
        return notificacaoService.marcarComoLida(id);
    }

    @PatchMapping("/ler-todas")
    @Operation(summary = "Marcar todas as notificacoes nao lidas do usuario como lidas")
    public Map<String, Integer> marcarTodasComoLidas() {
        return Map.of("marcadasComoLidas", notificacaoService.marcarTodasComoLidas());
    }

    @PostMapping("/verificar-alertas")
    @Operation(summary = "Disparar verificacao de prazos fatais e contas a pagar proximos do vencimento")
    public ResultadoAlertas verificarAlertas(@RequestParam(required = false) Integer diasAntecedencia) {
        return alertasService.verificarAlertasDoEscritorioAtual(diasAntecedencia);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remover notificacao (soft delete)")
    public void remover(@PathVariable UUID id) {
        notificacaoService.remover(id);
    }
}
