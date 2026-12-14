package com.projetoadvogado.financeiro.repository;

import com.projetoadvogado.financeiro.domain.MovimentacaoFinanceira;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface MovimentacaoFinanceiraRepository extends JpaRepository<MovimentacaoFinanceira, UUID> {

    @EntityGraph(attributePaths = {"contaBancaria", "categoria", "centroCusto"})
    List<MovimentacaoFinanceira> findAllByDataMovimentacaoBetweenOrderByDataMovimentacaoDescCreatedAtDesc(
            LocalDate inicio, LocalDate fim);
}
