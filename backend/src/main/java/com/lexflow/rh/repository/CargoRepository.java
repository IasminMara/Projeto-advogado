package com.lexflow.rh.repository;

import com.lexflow.rh.domain.Cargo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CargoRepository extends JpaRepository<Cargo, UUID> {
    List<Cargo> findAllByOrderByNomeAsc();
    boolean existsByNomeIgnoreCase(String nome);
}
