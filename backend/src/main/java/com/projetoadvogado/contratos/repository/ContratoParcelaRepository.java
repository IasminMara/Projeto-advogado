package com.projetoadvogado.contratos.repository;

import com.projetoadvogado.contratos.domain.ContratoParcela;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ContratoParcelaRepository extends JpaRepository<ContratoParcela, UUID> {
    List<ContratoParcela> findAllByContratoIdOrderByNumeroParcelaAsc(UUID contratoId);
    boolean existsByContratoId(UUID contratoId);
}
