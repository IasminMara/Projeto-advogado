package com.projetoadvogado.financeiro.repository;

import com.projetoadvogado.financeiro.domain.CategoriaFinanceira;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CategoriaFinanceiraRepository extends JpaRepository<CategoriaFinanceira, UUID> {
    List<CategoriaFinanceira> findAllByOrderByCodigoAsc();
    List<CategoriaFinanceira> findAllByTipoOrderByCodigoAsc(CategoriaFinanceira.Tipo tipo);
    boolean existsByCodigoIgnoreCase(String codigo);
}
