package com.projetoadvogado.iam.repository;

import com.projetoadvogado.iam.domain.SessaoAcesso;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SessaoAcessoRepository extends JpaRepository<SessaoAcesso, UUID> {

    Optional<SessaoAcesso> findByCodigoRenovacaoCriptografadoAndExcluidoEmIsNull(String hash);

    List<SessaoAcesso> findAllByUsuarioIdAndRevogadaFalseAndExcluidoEmIsNull(UUID usuarioId);

    List<SessaoAcesso> findAllByRevogadaFalseAndExcluidoEmIsNull();

    @Query(value = """
            SELECT s.escritorio_id
            FROM sessoes_acesso s
            WHERE s.codigo_renovacao_criptografado = :hash
              AND s.excluido_em IS NULL
            LIMIT 1
            """, nativeQuery = true)
    Optional<String> findTenantIdByCodigoHash(@Param("hash") String hash);
}
