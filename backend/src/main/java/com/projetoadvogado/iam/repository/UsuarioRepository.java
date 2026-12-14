package com.projetoadvogado.iam.repository;

import com.projetoadvogado.iam.domain.Usuario;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UsuarioRepository extends JpaRepository<Usuario, UUID> {

    @EntityGraph(attributePaths = {"grupos", "grupos.permissoes"})
    List<Usuario> findAllByDeletedAtIsNullOrderByNomeAsc();

    @EntityGraph(attributePaths = {"grupos", "grupos.permissoes"})
    Optional<Usuario> findByIdAndDeletedAtIsNull(UUID id);

    @EntityGraph(attributePaths = {"grupos", "grupos.permissoes"})
    Optional<Usuario> findByEmailIgnoreCaseAndDeletedAtIsNull(String email);

    boolean existsByEmailIgnoreCaseAndDeletedAtIsNull(String email);

    /**
     * Consulta nativa usada exclusivamente no login para descobrir a qual escritorio
     * um e-mail pertence antes de estabelecer o TenantContext.
     */
    @Query(value = """
            SELECT u.escritorio_id
            FROM usuarios u
            JOIN escritorios e ON e.id = u.escritorio_id
            WHERE LOWER(u.email) = LOWER(:email)
              AND u.deleted_at IS NULL
              AND e.deleted_at IS NULL
              AND (:cnpj IS NULL OR e.cnpj = :cnpj)
            """, nativeQuery = true)
    List<String> findTenantIdsForLogin(@Param("email") String email, @Param("cnpj") String cnpj);
}
