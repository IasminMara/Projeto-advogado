package com.projetoadvogado.contratos.repository;

import com.projetoadvogado.contratos.domain.Contrato;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ContratoRepository extends JpaRepository<Contrato, UUID> {

    @EntityGraph(attributePaths = {"cliente", "funcionario"})
    List<Contrato> findAllByDeletedAtIsNullOrderByDataInicioDesc();

    @EntityGraph(attributePaths = {"cliente", "funcionario"})
    List<Contrato> findAllByClienteIdAndDeletedAtIsNullOrderByDataInicioDesc(UUID clienteId);

    @EntityGraph(attributePaths = {"cliente", "funcionario"})
    Optional<Contrato> findByIdAndDeletedAtIsNull(UUID id);

    boolean existsByNumeroContratoIgnoreCaseAndDeletedAtIsNull(String numeroContrato);
}
