package com.projetoadvogado.processos.service;

import com.projetoadvogado.clientes.domain.Cliente;
import com.projetoadvogado.clientes.repository.ClienteRepository;
import com.projetoadvogado.processos.domain.Processo;
import com.projetoadvogado.processos.domain.Tarefa;
import com.projetoadvogado.processos.dto.TarefaDtos.TarefaRequest;
import com.projetoadvogado.processos.dto.TarefaDtos.TarefaResponse;
import com.projetoadvogado.processos.repository.ProcessoRepository;
import com.projetoadvogado.processos.repository.TarefaRepository;
import com.projetoadvogado.rh.domain.Funcionario;
import com.projetoadvogado.rh.repository.FuncionarioRepository;
import com.projetoadvogado.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class TarefaService {

    private final TarefaRepository tarefaRepository;
    private final ClienteRepository clienteRepository;
    private final ProcessoRepository processoRepository;
    private final FuncionarioRepository funcionarioRepository;

    public TarefaService(
            TarefaRepository tarefaRepository,
            ClienteRepository clienteRepository,
            ProcessoRepository processoRepository,
            FuncionarioRepository funcionarioRepository
    ) {
        this.tarefaRepository = tarefaRepository;
        this.clienteRepository = clienteRepository;
        this.processoRepository = processoRepository;
        this.funcionarioRepository = funcionarioRepository;
    }

    @Transactional(readOnly = true)
    public List<TarefaResponse> listar(Tarefa.Status status, UUID responsavelId) {
        List<Tarefa> lista;
        if (status != null) {
            lista = tarefaRepository.findAllByStatusAndExcluidoEmIsNullOrderByDataPrevistaAscCriadoEmDesc(status);
        } else if (responsavelId != null) {
            lista = tarefaRepository.findAllByResponsavelIdAndExcluidoEmIsNullOrderByDataPrevistaAscCriadoEmDesc(responsavelId);
        } else {
            lista = tarefaRepository.findAllByExcluidoEmIsNullOrderByDataPrevistaAscCriadoEmDesc();
        }
        return lista.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public TarefaResponse buscarPorId(UUID id) {
        return toResponse(requireTarefa(id));
    }

    @Transactional
    public TarefaResponse criar(TarefaRequest req) {
        Tarefa t = new Tarefa();
        applyFields(t, req);
        return toResponse(tarefaRepository.save(t));
    }

    @Transactional
    public TarefaResponse atualizar(UUID id, TarefaRequest req) {
        Tarefa t = requireTarefa(id);
        applyFields(t, req);
        return toResponse(tarefaRepository.save(t));
    }

    @Transactional
    public TarefaResponse alterarStatus(UUID id, Tarefa.Status status) {
        Tarefa t = requireTarefa(id);
        t.setStatus(status);
        t.setConcluidaEm(status == Tarefa.Status.CONCLUIDA ? Instant.now() : null);
        return toResponse(tarefaRepository.save(t));
    }

    @Transactional
    public void remover(UUID id) {
        Tarefa t = requireTarefa(id);
        t.setStatus(Tarefa.Status.CANCELADA);
        t.marcarExcluido();
        tarefaRepository.save(t);
    }

    private Tarefa requireTarefa(UUID id) {
        return tarefaRepository.findByIdAndExcluidoEmIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tarefa nao encontrada."));
    }

    private void applyFields(Tarefa t, TarefaRequest req) {
        Cliente cliente = req.clienteId() != null
                ? clienteRepository.findByIdAndExcluidoEmIsNull(req.clienteId())
                .orElseThrow(() -> new ResourceNotFoundException("Cliente nao encontrado."))
                : null;
        Processo processo = req.processoId() != null
                ? processoRepository.findByIdAndExcluidoEmIsNull(req.processoId())
                .orElseThrow(() -> new ResourceNotFoundException("Processo nao encontrado."))
                : null;
        Funcionario resp = req.responsavelId() != null
                ? funcionarioRepository.findByIdAndExcluidoEmIsNull(req.responsavelId())
                .orElseThrow(() -> new ResourceNotFoundException("Funcionario responsavel nao encontrado."))
                : null;

        t.setCliente(cliente);
        t.setProcesso(processo);
        t.setResponsavel(resp);
        t.setTitulo(req.titulo().trim());
        t.setDescricao(req.descricao());
        t.setDataPrevista(req.dataPrevista());
        t.setPrioridade(req.prioridade() != null ? req.prioridade() : Tarefa.Prioridade.MEDIA);
        Tarefa.Status novoStatus = req.status() != null ? req.status() : Tarefa.Status.PENDENTE;
        t.setStatus(novoStatus);
        if (novoStatus == Tarefa.Status.CONCLUIDA && t.getConcluidaEm() == null) {
            t.setConcluidaEm(Instant.now());
        }
    }

    private TarefaResponse toResponse(Tarefa t) {
        return new TarefaResponse(
                t.getId(),
                t.getCliente() != null ? t.getCliente().getId() : null,
                t.getCliente() != null ? t.getCliente().getNomeRazaoSocial() : null,
                t.getProcesso() != null ? t.getProcesso().getId() : null,
                t.getProcesso() != null ? t.getProcesso().getNumeroCnj() : null,
                t.getResponsavel() != null ? t.getResponsavel().getId() : null,
                t.getResponsavel() != null ? t.getResponsavel().getNomeCompleto() : null,
                t.getTitulo(),
                t.getDescricao(),
                t.getDataPrevista(),
                t.getConcluidaEm(),
                t.getPrioridade(),
                t.getStatus()
        );
    }
}
