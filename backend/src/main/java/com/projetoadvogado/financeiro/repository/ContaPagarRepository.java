package com.projetoadvogado.financeiro.repository;

import com.projetoadvogado.financeiro.domain.ContaPagar;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ContaPagarRepository extends JpaRepository<ContaPagar, UUID> {

    @EntityGraph(attributePaths = {"fornecedor", "funcionario", "categoria", "centroCusto"})
    List<ContaPagar> findAllByDeletedAtIsNullOrderByDataVencimentoAsc();

    @EntityGraph(attributePaths = {"fornecedor", "funcionario", "categoria", "centroCusto"})
    List<ContaPagar> findAllByStatusAndDeletedAtIsNullOrderByDataVencimentoAsc(ContaPagar.Status status);

    @EntityGraph(attributePaths = {"fornecedor", "funcionario", "categoria", "centroCusto"})
    List<ContaPagar> findAllByStatusInAndDataVencimentoBetweenAndDeletedAtIsNull(
            Collection<ContaPagar.Status> statuses, LocalDate inicio, LocalDate fim);

    @EntityGraph(attributePaths = {"fornecedor", "funcionario", "categoria", "centroCusto"})
    Optional<ContaPagar> findByIdAndDeletedAtIsNull(UUID id);

    boolean existsByFuncionarioIdAndDataCompetenciaAndDeletedAtIsNull(UUID funcionarioId, LocalDate dataCompetencia);
}
