-- =============================================================================
-- V10: Recuperacao Segura de Senha (Etapa 19 - Issue #37)
--      Tabela tokens_recuperacao_senha (UUID + hash SHA-256 + 9 colunas auditoria/IP)
-- Banco: MySQL 8.4 (utf8mb4)
-- =============================================================================

CREATE TABLE tokens_recuperacao_senha (
    id                VARCHAR(36)  NOT NULL,
    escritorio_id     VARCHAR(36)  NOT NULL,
    usuario_id        VARCHAR(36)  NOT NULL,
    codigo_hash       VARCHAR(128) NOT NULL,
    expira_em         DATETIME(6)  NOT NULL,
    utilizado         BOOLEAN      NOT NULL DEFAULT FALSE,
    criado_em         DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    criado_por_id     VARCHAR(36)  NULL,
    ip_criacao        VARCHAR(64)  NULL,
    atualizado_em     DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    atualizado_por_id VARCHAR(36)  NULL,
    ip_atualizacao    VARCHAR(64)  NULL,
    excluido_em       DATETIME(6)  NULL,
    excluido_por_id   VARCHAR(36)  NULL,
    ip_exclusao       VARCHAR(64)  NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_token_rec_hash (codigo_hash),
    INDEX idx_token_rec_usuario (escritorio_id, usuario_id, utilizado),
    CONSTRAINT fk_token_rec_escritorio FOREIGN KEY (escritorio_id) REFERENCES escritorios(id),
    CONSTRAINT fk_token_rec_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
