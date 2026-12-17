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

    @EntityGraph(attributePaths = {"vinculosGrupos.grupo", "vinculosGrupos.grupo.vinculosPermissoes.permissao"})
    List<Usuario> findAllByExcluidoEmIsNullOrderByNomeAsc();

    @EntityGraph(attributePaths = {"vinculosGrupos.grupo", "vinculosGrupos.grupo.vinculosPermissoes.permissao"})
    Optional<Usuario> findByIdAndExcluidoEmIsNull(UUID id);

    @EntityGraph(attributePaths = {"vinculosGrupos.grupo", "vinculosGrupos.grupo.vinculosPermissoes.permissao"})
    Optional<Usuario> findByEmailIgnoreCaseAndExcluidoEmIsNull(String email);

    @EntityGraph(attributePaths = {"vinculosGrupos.grupo", "vinculosGrupos.grupo.vinculosPermissoes.permissao"})
    Optional<Usuario> findByClienteIdAndExcluidoEmIsNull(UUID clienteId);

    boolean existsByEmailIgnoreCaseAndExcluidoEmIsNull(String email);

    /**
     * Consulta nativa usada exclusivamente no login para descobrir a qual escritorio
     * um e-mail pertence antes de estabelecer o TenantContext.
     */
    @Query(value = """
            SELECT u.escritorio_id
            FROM usuarios u
            JOIN escritorios e ON e.id = u.escritorio_id
            WHERE LOWER(u.email) = LOWER(:email)
              AND u.excluido_em IS NULL
              AND e.excluido_em IS NULL
              AND (:cnpj IS NULL OR e.cnpj = :cnpj)
            """, nativeQuery = true)
    List<String> findTenantIdsForLogin(@Param("email") String email, @Param("cnpj") String cnpj);
}
