package com.projetoadvogado.financeiro.repository;

import com.projetoadvogado.financeiro.domain.ContaReceber;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ContaReceberRepository extends JpaRepository<ContaReceber, UUID> {

    @EntityGraph(attributePaths = {"cliente", "categoria", "centroCusto"})
    List<ContaReceber> findAllByExcluidoEmIsNullOrderByDataVencimentoAsc();

    @EntityGraph(attributePaths = {"cliente", "categoria", "centroCusto"})
    List<ContaReceber> findAllByStatusAndExcluidoEmIsNullOrderByDataVencimentoAsc(ContaReceber.Status status);

    @EntityGraph(attributePaths = {"cliente", "categoria", "centroCusto"})
    List<ContaReceber> findAllByStatusInAndDataVencimentoBetweenAndExcluidoEmIsNull(
            Collection<ContaReceber.Status> statuses, LocalDate inicio, LocalDate fim);

    @EntityGraph(attributePaths = {"cliente", "categoria", "centroCusto"})
    Optional<ContaReceber> findByIdAndExcluidoEmIsNull(UUID id);
}
