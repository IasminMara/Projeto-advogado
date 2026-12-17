-- =============================================================================
-- V9: Portal do Cliente (Etapa 12 - Fase 1)
--     - Vincula usuario opcionalmente a um cliente_id (acesso exclusivo ao Portal)
--     - Adiciona visivel_cliente em processo_documentos (controle do advogado)
--     - Cadastra permissao PORTAL_CLIENTE:LER no catalogo global de permissoes
-- Banco: MySQL 8.4 (utf8mb4)
-- =============================================================================

ALTER TABLE usuarios
    ADD COLUMN cliente_id VARCHAR(36) NULL,
    ADD INDEX idx_usuarios_cliente (escritorio_id, cliente_id),
    ADD CONSTRAINT fk_usuarios_cliente FOREIGN KEY (cliente_id) REFERENCES clientes(id);

ALTER TABLE processo_documentos
    ADD COLUMN visivel_cliente BOOLEAN NOT NULL DEFAULT TRUE;

INSERT INTO permissoes (id, codigo, modulo, recurso, acao, descricao)
VALUES (
    '99000000-0000-4000-8000-000000000001',
    'PORTAL_CLIENTE:LER',
    'PORTAL_CLIENTE',
    'PORTAL_CLIENTE',
    'LER',
    'Consultar proprios processos, andamentos, documentos e contratos no Portal do Cliente'
)
ON DUPLICATE KEY UPDATE descricao = VALUES(descricao);
