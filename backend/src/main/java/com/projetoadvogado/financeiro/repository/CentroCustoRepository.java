package com.projetoadvogado.financeiro.repository;

import com.projetoadvogado.financeiro.domain.CentroCusto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CentroCustoRepository extends JpaRepository<CentroCusto, UUID> {
    List<CentroCusto> findAllByOrderByCodigoAsc();
    boolean existsByCodigoIgnoreCase(String codigo);
}
