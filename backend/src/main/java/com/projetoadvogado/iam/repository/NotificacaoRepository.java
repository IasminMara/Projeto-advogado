package com.projetoadvogado.iam.repository;

import com.projetoadvogado.iam.domain.Notificacao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificacaoRepository extends JpaRepository<Notificacao, UUID> {
    List<Notificacao> findAllByUsuarioIdAndExcluidoEmIsNullOrderByCriadoEmDesc(UUID usuarioId);
    List<Notificacao> findAllByUsuarioIdAndLidaFalseAndExcluidoEmIsNullOrderByCriadoEmDesc(UUID usuarioId);
    Optional<Notificacao> findByIdAndUsuarioIdAndExcluidoEmIsNull(UUID id, UUID usuarioId);
    boolean existsByUsuarioIdAndEntidadeReferenciaAndEntidadeIdAndLidaFalseAndExcluidoEmIsNull(
            UUID usuarioId, String entidadeReferencia, UUID entidadeId);
}
