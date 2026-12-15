package com.projetoadvogado.contratos.repository;

import com.projetoadvogado.contratos.domain.Contrato;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ContratoRepository extends JpaRepository<Contrato, UUID> {

    @EntityGraph(attributePaths = {"cliente", "fornecedor", "funcionario"})
    List<Contrato> findAllByExcluidoEmIsNullOrderByDataInicioDesc();

    @EntityGraph(attributePaths = {"cliente", "fornecedor", "funcionario"})
    List<Contrato> findAllByClienteIdAndExcluidoEmIsNullOrderByDataInicioDesc(UUID clienteId);

    @EntityGraph(attributePaths = {"cliente", "fornecedor", "funcionario"})
    Optional<Contrato> findByIdAndExcluidoEmIsNull(UUID id);

    boolean existsByNumeroContratoIgnoreCaseAndExcluidoEmIsNull(String numeroContrato);
}
