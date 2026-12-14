package com.projetoadvogado.rh.repository;

import com.projetoadvogado.rh.domain.Departamento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DepartamentoRepository extends JpaRepository<Departamento, UUID> {
    List<Departamento> findAllByOrderByNomeAsc();
    boolean existsByNomeIgnoreCase(String nome);
}
