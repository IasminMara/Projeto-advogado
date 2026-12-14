package com.projetoadvogado.financeiro.repository;

import com.projetoadvogado.financeiro.domain.ContaBancaria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ContaBancariaRepository extends JpaRepository<ContaBancaria, UUID> {
    List<ContaBancaria> findAllByAtivoTrueOrderByNomeAsc();
    List<ContaBancaria> findAllByOrderByNomeAsc();
    boolean existsByNomeIgnoreCase(String nome);
}
