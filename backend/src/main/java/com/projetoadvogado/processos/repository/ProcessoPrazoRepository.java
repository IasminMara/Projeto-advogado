package com.projetoadvogado.processos.repository;

import com.projetoadvogado.processos.domain.ProcessoPrazo;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProcessoPrazoRepository extends JpaRepository<ProcessoPrazo, UUID> {

    @EntityGraph(attributePaths = {"processo", "responsavel"})
    List<ProcessoPrazo> findAllByProcessoIdOrderByDataLimiteAsc(UUID processoId);

    @EntityGraph(attributePaths = {"processo", "responsavel"})
    List<ProcessoPrazo> findAllByStatusOrderByDataLimiteAsc(ProcessoPrazo.Status status);

    @EntityGraph(attributePaths = {"processo", "responsavel"})
    List<ProcessoPrazo> findAllByOrderByDataLimiteAsc();

    @EntityGraph(attributePaths = {"processo", "responsavel"})
    Optional<ProcessoPrazo> findById(UUID id);

    @EntityGraph(attributePaths = {"processo", "responsavel"})
    List<ProcessoPrazo> findAllByStatusAndDataLimiteLessThanEqualAndExcluidoEmIsNullOrderByDataLimiteAsc(
            ProcessoPrazo.Status status, Instant limite);
}
