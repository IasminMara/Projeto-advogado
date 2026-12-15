package com.projetoadvogado.processos.repository;

import com.projetoadvogado.processos.domain.Tarefa;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TarefaRepository extends JpaRepository<Tarefa, UUID> {

    @EntityGraph(attributePaths = {"cliente", "processo", "responsavel"})
    List<Tarefa> findAllByExcluidoEmIsNullOrderByDataPrevistaAscCriadoEmDesc();

    @EntityGraph(attributePaths = {"cliente", "processo", "responsavel"})
    List<Tarefa> findAllByStatusAndExcluidoEmIsNullOrderByDataPrevistaAscCriadoEmDesc(Tarefa.Status status);

    @EntityGraph(attributePaths = {"cliente", "processo", "responsavel"})
    List<Tarefa> findAllByResponsavelIdAndExcluidoEmIsNullOrderByDataPrevistaAscCriadoEmDesc(UUID responsavelId);

    @EntityGraph(attributePaths = {"cliente", "processo", "responsavel"})
    Optional<Tarefa> findByIdAndExcluidoEmIsNull(UUID id);
}
