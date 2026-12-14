package com.projetoadvogado.iam.repository;

import com.projetoadvogado.iam.domain.UsuarioPermissaoOverride;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UsuarioPermissaoOverrideRepository extends JpaRepository<UsuarioPermissaoOverride, UUID> {

    @EntityGraph(attributePaths = "permissao")
    List<UsuarioPermissaoOverride> findAllByUsuarioId(UUID usuarioId);

    Optional<UsuarioPermissaoOverride> findByUsuarioIdAndPermissaoId(UUID usuarioId, UUID permissaoId);
}
