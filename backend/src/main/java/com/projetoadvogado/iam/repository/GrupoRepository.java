package com.projetoadvogado.iam.repository;

import com.projetoadvogado.iam.domain.Grupo;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GrupoRepository extends JpaRepository<Grupo, UUID> {

    @EntityGraph(attributePaths = "permissoes")
    List<Grupo> findAllByDeletedAtIsNullOrderByNomeAsc();

    @EntityGraph(attributePaths = "permissoes")
    Optional<Grupo> findByIdAndDeletedAtIsNull(UUID id);

    boolean existsByNomeIgnoreCaseAndDeletedAtIsNull(String nome);
}
