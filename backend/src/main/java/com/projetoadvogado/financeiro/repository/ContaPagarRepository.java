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
    List<ContaPagar> findAllByExcluidoEmIsNullOrderByDataVencimentoAsc();

    @EntityGraph(attributePaths = {"fornecedor", "funcionario", "categoria", "centroCusto"})
    List<ContaPagar> findAllByStatusAndExcluidoEmIsNullOrderByDataVencimentoAsc(ContaPagar.Status status);

    @EntityGraph(attributePaths = {"fornecedor", "funcionario", "categoria", "centroCusto"})
    List<ContaPagar> findAllByStatusInAndDataVencimentoBetweenAndExcluidoEmIsNull(
            Collection<ContaPagar.Status> statuses, LocalDate inicio, LocalDate fim);

    @EntityGraph(attributePaths = {"fornecedor", "funcionario", "categoria", "centroCusto"})
    Optional<ContaPagar> findByIdAndExcluidoEmIsNull(UUID id);

    boolean existsByFuncionarioIdAndDataCompetenciaAndExcluidoEmIsNull(UUID funcionarioId, LocalDate dataCompetencia);

    @EntityGraph(attributePaths = {"fornecedor", "categoria"})
    List<ContaPagar> findAllByStatusInAndDataVencimentoLessThanEqualAndExcluidoEmIsNullOrderByDataVencimentoAsc(
            List<ContaPagar.Status> statuses, LocalDate limite);
}
