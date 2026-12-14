package com.projetoadvogado.rh.repository;

import com.projetoadvogado.rh.domain.TipoVinculo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TipoVinculoRepository extends JpaRepository<TipoVinculo, UUID> {
    List<TipoVinculo> findAllByOrderByNomeAsc();
    Optional<TipoVinculo> findByCodigoIgnoreCase(String codigo);
    boolean existsByCodigoIgnoreCase(String codigo);
}
