package com.projetoadvogado.iam.repository;

import com.projetoadvogado.iam.domain.Escritorio;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EscritorioRepository extends JpaRepository<Escritorio, UUID> {
    boolean existsByCnpj(String cnpj);
    Optional<Escritorio> findByCnpj(String cnpj);
    List<Escritorio> findAllByExcluidoEmIsNullAndStatus(String status);
}
