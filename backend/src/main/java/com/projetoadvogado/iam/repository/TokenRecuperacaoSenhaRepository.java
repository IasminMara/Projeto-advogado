package com.projetoadvogado.iam.repository;

import com.projetoadvogado.iam.domain.TokenRecuperacaoSenha;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface TokenRecuperacaoSenhaRepository extends JpaRepository<TokenRecuperacaoSenha, UUID> {

    Optional<TokenRecuperacaoSenha> findByCodigoHashAndExcluidoEmIsNull(String codigoHash);

    @Query(value = """
            SELECT t.escritorio_id
            FROM tokens_recuperacao_senha t
            WHERE t.codigo_hash = :hash
              AND t.excluido_em IS NULL
            LIMIT 1
            """, nativeQuery = true)
    Optional<String> findTenantIdByCodigoHash(@Param("hash") String hash);
}
