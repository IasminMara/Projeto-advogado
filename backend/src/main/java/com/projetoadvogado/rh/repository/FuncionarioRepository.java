package com.projetoadvogado.rh.repository;

import com.projetoadvogado.rh.domain.Funcionario;
import com.projetoadvogado.rh.domain.FuncionarioStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FuncionarioRepository extends JpaRepository<Funcionario, UUID> {

    @EntityGraph(attributePaths = {"tipoVinculo", "departamento", "cargo"})
    List<Funcionario> findAllByDeletedAtIsNullOrderByNomeCompletoAsc();

    @EntityGraph(attributePaths = {"tipoVinculo", "departamento", "cargo"})
    List<Funcionario> findAllByStatusAndDeletedAtIsNullOrderByNomeCompletoAsc(FuncionarioStatus status);

    @EntityGraph(attributePaths = {"tipoVinculo", "departamento", "cargo"})
    List<Funcionario> findAllByTipoVinculoIdAndDeletedAtIsNullOrderByNomeCompletoAsc(UUID tipoVinculoId);

    @EntityGraph(attributePaths = {"tipoVinculo", "departamento", "cargo"})
    Optional<Funcionario> findByIdAndDeletedAtIsNull(UUID id);

    boolean existsByCpfCnpjAndDeletedAtIsNull(String cpfCnpj);
}
