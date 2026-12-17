package com.projetoadvogado.iam.repository;

import com.projetoadvogado.iam.domain.Grupo;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GrupoRepository extends JpaRepository<Grupo, UUID> {

    @EntityGraph(attributePaths = "vinculosPermissoes.permissao")
    List<Grupo> findAllByExcluidoEmIsNullOrderByNomeAsc();

    @EntityGraph(attributePaths = "vinculosPermissoes.permissao")
    Optional<Grupo> findByIdAndExcluidoEmIsNull(UUID id);

    @EntityGraph(attributePaths = "vinculosPermissoes.permissao")
    Optional<Grupo> findByNomeIgnoreCaseAndExcluidoEmIsNull(String nome);

    boolean existsByNomeIgnoreCaseAndExcluidoEmIsNull(String nome);
}
