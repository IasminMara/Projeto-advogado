package com.projetoadvogado.processos.repository;

import com.projetoadvogado.processos.domain.Processo;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProcessoRepository extends JpaRepository<Processo, UUID> {

    @EntityGraph(attributePaths = {"cliente", "contrato", "advogadoResponsavel"})
    List<Processo> findAllByDeletedAtIsNullOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"cliente", "contrato", "advogadoResponsavel"})
    List<Processo> findAllByStatusAndDeletedAtIsNullOrderByCreatedAtDesc(Processo.Status status);

    @EntityGraph(attributePaths = {"cliente", "contrato", "advogadoResponsavel"})
    List<Processo> findAllByClienteIdAndDeletedAtIsNullOrderByCreatedAtDesc(UUID clienteId);

    @EntityGraph(attributePaths = {"cliente", "contrato", "advogadoResponsavel"})
    Optional<Processo> findByIdAndDeletedAtIsNull(UUID id);

    boolean existsByNumeroCnjIgnoreCaseAndDeletedAtIsNull(String numeroCnj);
}
