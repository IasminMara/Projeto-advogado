-- =============================================================================
-- V8: Completar TODAS as 35 tabelas e campos extras aprovados no MER v2
--     - Campos extras: clientes.rg_ie, contratos.fornecedor_id,
--       processo_partes.advogado_nome/oab, contas_a_pagar/receber.forma_pagamento
--       e chave_comprovante
--     - 6 Novas tabelas: sessoes_acesso, notificacoes, cliente_contatos,
--       processo_responsaveis, processo_documentos e tarefas
-- Banco: MySQL 8.4 (utf8mb4)
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 1. CAMPOS EXTRAS EM TABELAS EXISTENTES
-- -----------------------------------------------------------------------------

ALTER TABLE clientes
    ADD COLUMN rg_ie VARCHAR(40) NULL;

ALTER TABLE contratos
    ADD COLUMN fornecedor_id VARCHAR(36) NULL,
    ADD INDEX idx_contratos_fornecedor (escritorio_id, fornecedor_id),
    ADD CONSTRAINT fk_ctr_fornecedor FOREIGN KEY (fornecedor_id) REFERENCES fornecedores(id);

ALTER TABLE processo_partes
    ADD COLUMN advogado_nome VARCHAR(200) NULL,
    ADD COLUMN advogado_oab  VARCHAR(40)  NULL;

ALTER TABLE contas_a_pagar
    ADD COLUMN forma_pagamento   VARCHAR(30)  NULL,
    ADD COLUMN chave_comprovante VARCHAR(500) NULL,
    ADD CONSTRAINT chk_cp_forma_pag CHECK (
        forma_pagamento IS NULL OR forma_pagamento IN ('PIX', 'BOLETO', 'TRANSFERENCIA', 'CARTAO', 'DINHEIRO')
    );

ALTER TABLE contas_a_receber
    ADD COLUMN forma_pagamento   VARCHAR(30)  NULL,
    ADD COLUMN chave_comprovante VARCHAR(500) NULL,
    ADD CONSTRAINT chk_cr_forma_pag CHECK (
        forma_pagamento IS NULL OR forma_pagamento IN ('PIX', 'BOLETO', 'TRANSFERENCIA', 'CARTAO', 'DINHEIRO')
    );

-- -----------------------------------------------------------------------------
-- 2. NOVAS TABELAS DO DOMINIO ACESSO, SEGURANCA E NOTIFICACOES
-- -----------------------------------------------------------------------------

CREATE TABLE sessoes_acesso (
    id                              VARCHAR(36)  NOT NULL,
    escritorio_id                   VARCHAR(36)  NOT NULL,
    usuario_id                      VARCHAR(36)  NOT NULL,
    codigo_renovacao_criptografado  VARCHAR(128) NOT NULL,
    dispositivo                     VARCHAR(200) NULL,
    expira_em                       DATETIME(6)  NOT NULL,
    revogada                        BOOLEAN      NOT NULL DEFAULT FALSE,
    criado_em                       DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    criado_por_id                   VARCHAR(36)  NULL,
    ip_criacao                      VARCHAR(64)  NULL,
    atualizado_em                   DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    atualizado_por_id               VARCHAR(36)  NULL,
    ip_atualizacao                  VARCHAR(64)  NULL,
    excluido_em                     DATETIME(6)  NULL,
    excluido_por_id                 VARCHAR(36)  NULL,
    ip_exclusao                     VARCHAR(64)  NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_sessoes_codigo_hash (codigo_renovacao_criptografado),
    INDEX idx_sessoes_escritorio_usuario (escritorio_id, usuario_id),
    CONSTRAINT fk_ses_escritorio     FOREIGN KEY (escritorio_id)     REFERENCES escritorios(id),
    CONSTRAINT fk_ses_usuario        FOREIGN KEY (usuario_id)        REFERENCES usuarios(id) ON DELETE CASCADE,
    CONSTRAINT fk_ses_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    CONSTRAINT fk_ses_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    CONSTRAINT fk_ses_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE notificacoes (
    id                  VARCHAR(36)  NOT NULL,
    escritorio_id       VARCHAR(36)  NOT NULL,
    usuario_id          VARCHAR(36)  NOT NULL,
    tipo                VARCHAR(30)  NOT NULL,
    titulo              VARCHAR(200) NOT NULL,
    mensagem            TEXT         NOT NULL,
    entidade_referencia VARCHAR(60)  NULL,
    entidade_id         VARCHAR(36)  NULL,
    lida                BOOLEAN      NOT NULL DEFAULT FALSE,
    lida_em             DATETIME(6)  NULL,
    criado_em           DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    criado_por_id       VARCHAR(36)  NULL,
    ip_criacao          VARCHAR(64)  NULL,
    atualizado_em       DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    atualizado_por_id   VARCHAR(36)  NULL,
    ip_atualizacao      VARCHAR(64)  NULL,
    excluido_em         DATETIME(6)  NULL,
    excluido_por_id     VARCHAR(36)  NULL,
    ip_exclusao         VARCHAR(64)  NULL,
    PRIMARY KEY (id),
    INDEX idx_notif_escritorio_usuario_lida (escritorio_id, usuario_id, lida),
    CONSTRAINT chk_notif_tipo          CHECK (tipo IN ('PRAZO', 'FINANCEIRO', 'TAREFA', 'SISTEMA')),
    CONSTRAINT fk_notif_escritorio     FOREIGN KEY (escritorio_id)     REFERENCES escritorios(id),
    CONSTRAINT fk_notif_usuario        FOREIGN KEY (usuario_id)        REFERENCES usuarios(id) ON DELETE CASCADE,
    CONSTRAINT fk_notif_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    CONSTRAINT fk_notif_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    CONSTRAINT fk_notif_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------------------------------
-- 3. NOVAS TABELAS DO DOMINIO JURIDICO
-- -----------------------------------------------------------------------------

CREATE TABLE cliente_contatos (
    id                VARCHAR(36)  NOT NULL,
    escritorio_id     VARCHAR(36)  NOT NULL,
    cliente_id        VARCHAR(36)  NOT NULL,
    nome              VARCHAR(180) NOT NULL,
    cargo_funcao      VARCHAR(40)  NOT NULL DEFAULT 'OUTRO',
    email             VARCHAR(180) NULL,
    telefone          VARCHAR(30)  NULL,
    whatsapp          VARCHAR(30)  NULL,
    principal         BOOLEAN      NOT NULL DEFAULT FALSE,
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
    INDEX idx_ccont_escritorio_cliente (escritorio_id, cliente_id),
    CONSTRAINT chk_ccont_cargo         CHECK (cargo_funcao IN ('SOCIO', 'FINANCEIRO', 'JURIDICO', 'OUTRO')),
    CONSTRAINT fk_ccont_escritorio     FOREIGN KEY (escritorio_id)     REFERENCES escritorios(id),
    CONSTRAINT fk_ccont_cliente        FOREIGN KEY (cliente_id)        REFERENCES clientes(id) ON DELETE CASCADE,
    CONSTRAINT fk_ccont_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    CONSTRAINT fk_ccont_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    CONSTRAINT fk_ccont_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE processo_responsaveis (
    id                VARCHAR(36) NOT NULL,
    escritorio_id     VARCHAR(36) NOT NULL,
    processo_id       VARCHAR(36) NOT NULL,
    funcionario_id    VARCHAR(36) NOT NULL,
    papel             VARCHAR(30) NOT NULL DEFAULT 'CO_RESPONSAVEL',
    criado_em         DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    criado_por_id     VARCHAR(36) NULL,
    ip_criacao        VARCHAR(64) NULL,
    atualizado_em     DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    atualizado_por_id VARCHAR(36) NULL,
    ip_atualizacao    VARCHAR(64) NULL,
    excluido_em       DATETIME(6) NULL,
    excluido_por_id   VARCHAR(36) NULL,
    ip_exclusao       VARCHAR(64) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_proc_resp (processo_id, funcionario_id),
    INDEX idx_presp_escritorio_proc (escritorio_id, processo_id),
    CONSTRAINT chk_presp_papel         CHECK (papel IN ('RESPONSAVEL', 'CO_RESPONSAVEL', 'ESTAGIARIO')),
    CONSTRAINT fk_presp_escritorio     FOREIGN KEY (escritorio_id)     REFERENCES escritorios(id),
    CONSTRAINT fk_presp_processo       FOREIGN KEY (processo_id)       REFERENCES processos(id) ON DELETE CASCADE,
    CONSTRAINT fk_presp_funcionario    FOREIGN KEY (funcionario_id)    REFERENCES funcionarios(id),
    CONSTRAINT fk_presp_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    CONSTRAINT fk_presp_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    CONSTRAINT fk_presp_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE processo_documentos (
    id                VARCHAR(36)  NOT NULL,
    escritorio_id     VARCHAR(36)  NOT NULL,
    processo_id       VARCHAR(36)  NOT NULL,
    andamento_id      VARCHAR(36)  NULL,
    nome_arquivo      VARCHAR(255) NOT NULL,
    tipo_peca         VARCHAR(60)  NOT NULL,
    chave_arquivo     VARCHAR(500) NOT NULL,
    tipo_conteudo     VARCHAR(120) NULL,
    tamanho_em_bytes  BIGINT       NULL,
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
    INDEX idx_pdoc_escritorio_proc (escritorio_id, processo_id),
    CONSTRAINT fk_pdoc_escritorio     FOREIGN KEY (escritorio_id)     REFERENCES escritorios(id),
    CONSTRAINT fk_pdoc_processo       FOREIGN KEY (processo_id)       REFERENCES processos(id) ON DELETE CASCADE,
    CONSTRAINT fk_pdoc_andamento      FOREIGN KEY (andamento_id)      REFERENCES processo_andamentos(id),
    CONSTRAINT fk_pdoc_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    CONSTRAINT fk_pdoc_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    CONSTRAINT fk_pdoc_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE tarefas (
    id                VARCHAR(36)  NOT NULL,
    escritorio_id     VARCHAR(36)  NOT NULL,
    cliente_id        VARCHAR(36)  NULL,
    processo_id       VARCHAR(36)  NULL,
    responsavel_id    VARCHAR(36)  NULL,
    titulo            VARCHAR(200) NOT NULL,
    descricao         TEXT         NULL,
    data_prevista     DATETIME(6)  NULL,
    concluida_em      DATETIME(6)  NULL,
    prioridade        VARCHAR(20)  NOT NULL DEFAULT 'MEDIA',
    status            VARCHAR(20)  NOT NULL DEFAULT 'PENDENTE',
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
    INDEX idx_tar_escritorio_status (escritorio_id, status),
    INDEX idx_tar_escritorio_resp   (escritorio_id, responsavel_id),
    CONSTRAINT chk_tar_prioridade    CHECK (prioridade IN ('BAIXA', 'MEDIA', 'ALTA', 'URGENTE')),
    CONSTRAINT chk_tar_status        CHECK (status IN ('PENDENTE', 'EM_ANDAMENTO', 'CONCLUIDA', 'CANCELADA')),
    CONSTRAINT fk_tar_escritorio     FOREIGN KEY (escritorio_id)     REFERENCES escritorios(id),
    CONSTRAINT fk_tar_cliente        FOREIGN KEY (cliente_id)        REFERENCES clientes(id),
    CONSTRAINT fk_tar_processo       FOREIGN KEY (processo_id)       REFERENCES processos(id),
    CONSTRAINT fk_tar_responsavel    FOREIGN KEY (responsavel_id)    REFERENCES funcionarios(id),
    CONSTRAINT fk_tar_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    CONSTRAINT fk_tar_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    CONSTRAINT fk_tar_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
