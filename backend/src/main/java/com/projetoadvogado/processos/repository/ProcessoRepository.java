package com.projetoadvogado.processos.repository;

import com.projetoadvogado.processos.domain.Processo;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProcessoRepository extends JpaRepository<Processo, UUID> {

    @EntityGraph(attributePaths = {"cliente", "contrato", "advogadoResponsavel"})
    List<Processo> findAllByExcluidoEmIsNullOrderByCriadoEmDesc();

    @EntityGraph(attributePaths = {"cliente", "contrato", "advogadoResponsavel"})
    List<Processo> findAllByStatusAndExcluidoEmIsNullOrderByCriadoEmDesc(Processo.Status status);

    @EntityGraph(attributePaths = {"cliente", "contrato", "advogadoResponsavel"})
    List<Processo> findAllByClienteIdAndExcluidoEmIsNullOrderByCriadoEmDesc(UUID clienteId);

    @EntityGraph(attributePaths = {"cliente", "contrato", "advogadoResponsavel"})
    Optional<Processo> findByIdAndExcluidoEmIsNull(UUID id);

    @EntityGraph(attributePaths = {"cliente", "contrato", "advogadoResponsavel"})
    Optional<Processo> findByIdAndClienteIdAndExcluidoEmIsNull(UUID id, UUID clienteId);

    boolean existsByNumeroCnjIgnoreCaseAndExcluidoEmIsNull(String numeroCnj);
}
