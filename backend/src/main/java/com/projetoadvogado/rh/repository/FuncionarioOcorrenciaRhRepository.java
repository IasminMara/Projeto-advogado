package com.projetoadvogado.rh.repository;

import com.projetoadvogado.rh.domain.FuncionarioOcorrenciaRh;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FuncionarioOcorrenciaRhRepository extends JpaRepository<FuncionarioOcorrenciaRh, UUID> {

    @EntityGraph(attributePaths = "funcionario")
    List<FuncionarioOcorrenciaRh> findAllByFuncionarioIdOrderByDataInicioDesc(UUID funcionarioId);

    List<FuncionarioOcorrenciaRh> findAllByFuncionarioIdAndTipoAndStatusNotAndDataInicioBetween(
            UUID funcionarioId,
            FuncionarioOcorrenciaRh.Tipo tipo,
            FuncionarioOcorrenciaRh.Status excludedStatus,
            LocalDate inicio,
            LocalDate fim
    );

    @EntityGraph(attributePaths = "funcionario")
    Optional<FuncionarioOcorrenciaRh> findById(UUID id);
}
