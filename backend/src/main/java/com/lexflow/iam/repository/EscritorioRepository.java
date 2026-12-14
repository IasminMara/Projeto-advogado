package com.lexflow.iam.repository;

import com.lexflow.iam.domain.Escritorio;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface EscritorioRepository extends JpaRepository<Escritorio, UUID> {
    boolean existsByCnpj(String cnpj);
    Optional<Escritorio> findByCnpj(String cnpj);
}
