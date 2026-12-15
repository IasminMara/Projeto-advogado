package com.projetoadvogado.rh.repository;

import com.projetoadvogado.rh.domain.FuncionarioHistoricoRemuneracao;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface FuncionarioHistoricoRemuneracaoRepository extends JpaRepository<FuncionarioHistoricoRemuneracao, UUID> {

    @EntityGraph(attributePaths = "cargo")
    List<FuncionarioHistoricoRemuneracao> findAllByFuncionarioIdOrderByDataVigenciaDescCreatedAtDesc(UUID funcionarioId);
}
