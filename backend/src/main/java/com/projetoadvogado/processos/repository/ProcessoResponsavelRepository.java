package com.projetoadvogado.processos.repository;

import com.projetoadvogado.processos.domain.ProcessoResponsavel;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProcessoResponsavelRepository extends JpaRepository<ProcessoResponsavel, UUID> {

    @EntityGraph(attributePaths = "funcionario")
    List<ProcessoResponsavel> findAllByProcessoIdAndExcluidoEmIsNullOrderByCriadoEmAsc(UUID processoId);

    Optional<ProcessoResponsavel> findByProcessoIdAndFuncionarioId(UUID processoId, UUID funcionarioId);

    Optional<ProcessoResponsavel> findByIdAndProcessoIdAndExcluidoEmIsNull(UUID id, UUID processoId);
}
