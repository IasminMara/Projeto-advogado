package com.projetoadvogado.rh.repository;

import com.projetoadvogado.rh.domain.Cargo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CargoRepository extends JpaRepository<Cargo, UUID> {
    List<Cargo> findAllByOrderByNomeAsc();
    boolean existsByNomeIgnoreCase(String nome);
}
