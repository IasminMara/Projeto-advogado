-- =============================================================================
-- V5: Modulo Gerenciamento de Processos Juridicos
--     (Processos CNJ, Partes, Andamentos, Prazos/Audiencias e Custas)
-- Banco: MySQL 8.4 (utf8mb4)
-- =============================================================================

CREATE TABLE processos (
    id                      VARCHAR(36)    NOT NULL,
    escritorio_id           VARCHAR(36)    NOT NULL,
    numero_cnj              VARCHAR(30)    NOT NULL,
    titulo                  VARCHAR(200)   NOT NULL,
    cliente_id              VARCHAR(36)    NOT NULL,
    contrato_id             VARCHAR(36)    NULL,
    advogado_responsavel_id VARCHAR(36)    NULL,
    area_direito            VARCHAR(40)    NOT NULL,
    tribunal                VARCHAR(80)    NULL,
    vara_orgao              VARCHAR(120)   NULL,
    comarca                 VARCHAR(100)   NULL,
    uf                      VARCHAR(2)     NULL,
    fase_atual              VARCHAR(80)    NULL,
    status                  VARCHAR(30)    NOT NULL DEFAULT 'ATIVO',
    valor_causa             DECIMAL(15, 2) NULL,
    risco_perda             VARCHAR(20)    NULL,
    data_distribuicao       DATE           NULL,
    segredo_justica         BOOLEAN        NOT NULL DEFAULT FALSE,
    observacoes             TEXT           NULL,
    created_at              DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at              DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    deleted_at              DATETIME(6)    NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_processos_escritorio_cnj (escritorio_id, numero_cnj),
    INDEX idx_processos_escritorio (escritorio_id),
    INDEX idx_processos_cliente (escritorio_id, cliente_id),
    INDEX idx_processos_status (escritorio_id, status),
    CONSTRAINT chk_proc_area CHECK (area_direito IN ('CIVEL', 'TRABALHISTA', 'TRIBUTARIO', 'PENAL', 'EMPRESARIAL', 'PREVIDENCIARIO', 'FAMILIA', 'OUTRO')),
    CONSTRAINT chk_proc_status CHECK (status IN ('ATIVO', 'SUSPENSO', 'ARQUIVADO', 'ENCERRADO_EXITO', 'ENCERRADO_PERDA', 'ACORDO')),
    CONSTRAINT chk_proc_risco CHECK (risco_perda IS NULL OR risco_perda IN ('PROVAVEL', 'POSSIVEL', 'REMOTO')),
    CONSTRAINT fk_proc_escritorio FOREIGN KEY (escritorio_id) REFERENCES escritorios(id),
    CONSTRAINT fk_proc_cliente FOREIGN KEY (cliente_id) REFERENCES clientes(id),
    CONSTRAINT fk_proc_contrato FOREIGN KEY (contrato_id) REFERENCES contratos(id),
    CONSTRAINT fk_proc_advogado FOREIGN KEY (advogado_responsavel_id) REFERENCES funcionarios(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE processo_partes (
    id              VARCHAR(36)  NOT NULL,
    escritorio_id   VARCHAR(36)  NOT NULL,
    processo_id     VARCHAR(36)  NOT NULL,
    cliente_id      VARCHAR(36)  NULL,
    nome            VARCHAR(200) NOT NULL,
    cpf_cnpj        VARCHAR(18)  NULL,
    papel           VARCHAR(30)  NOT NULL,
    principal       BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    INDEX idx_pp_escritorio_proc (escritorio_id, processo_id),
    CONSTRAINT chk_pp_papel CHECK (papel IN ('AUTOR', 'REU', 'TERCEIRO_INTERESSADO', 'TESTEMUNHA', 'ADVOGADO_CONTRARIO')),
    CONSTRAINT fk_pp_escritorio FOREIGN KEY (escritorio_id) REFERENCES escritorios(id),
    CONSTRAINT fk_pp_processo FOREIGN KEY (processo_id) REFERENCES processos(id) ON DELETE CASCADE,
    CONSTRAINT fk_pp_cliente FOREIGN KEY (cliente_id) REFERENCES clientes(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE processo_andamentos (
    id                      VARCHAR(36)  NOT NULL,
    escritorio_id           VARCHAR(36)  NOT NULL,
    processo_id             VARCHAR(36)  NOT NULL,
    data_andamento          DATETIME(6)  NOT NULL,
    titulo                  VARCHAR(200) NOT NULL,
    descricao               TEXT         NULL,
    origem                  VARCHAR(30)  NOT NULL DEFAULT 'MANUAL',
    criado_por_usuario_id   VARCHAR(36)  NULL,
    created_at              DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at              DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    INDEX idx_pa_escritorio_proc_data (escritorio_id, processo_id, data_andamento),
    CONSTRAINT chk_pa_origem CHECK (origem IN ('MANUAL', 'TRIBUNAL_SYNC')),
    CONSTRAINT fk_pa_escritorio FOREIGN KEY (escritorio_id) REFERENCES escritorios(id),
    CONSTRAINT fk_pa_processo FOREIGN KEY (processo_id) REFERENCES processos(id) ON DELETE CASCADE,
    CONSTRAINT fk_pa_usuario FOREIGN KEY (criado_por_usuario_id) REFERENCES usuarios(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE processo_prazos (
    id              VARCHAR(36)  NOT NULL,
    escritorio_id   VARCHAR(36)  NOT NULL,
    processo_id     VARCHAR(36)  NOT NULL,
    responsavel_id  VARCHAR(36)  NULL,
    tipo            VARCHAR(30)  NOT NULL,
    titulo          VARCHAR(200) NOT NULL,
    descricao       TEXT         NULL,
    data_inicio     DATETIME(6)  NULL,
    data_limite     DATETIME(6)  NOT NULL,
    prioridade      VARCHAR(20)  NOT NULL DEFAULT 'MEDIA',
    status          VARCHAR(20)  NOT NULL DEFAULT 'PENDENTE',
    created_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    INDEX idx_ppr_escritorio_limite (escritorio_id, data_limite),
    INDEX idx_ppr_escritorio_status (escritorio_id, status),
    CONSTRAINT chk_ppr_tipo CHECK (tipo IN ('AUDIENCIA', 'PRAZO_FATAL', 'PROTOCOLO', 'PERICIA', 'REUNIAO')),
    CONSTRAINT chk_ppr_prioridade CHECK (prioridade IN ('BAIXA', 'MEDIA', 'ALTA', 'URGENTE')),
    CONSTRAINT chk_ppr_status CHECK (status IN ('PENDENTE', 'CONCLUIDO', 'ATRASADO', 'CANCELADO')),
    CONSTRAINT fk_ppr_escritorio FOREIGN KEY (escritorio_id) REFERENCES escritorios(id),
    CONSTRAINT fk_ppr_processo FOREIGN KEY (processo_id) REFERENCES processos(id) ON DELETE CASCADE,
    CONSTRAINT fk_ppr_responsavel FOREIGN KEY (responsavel_id) REFERENCES funcionarios(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Vinculo opcional entre lancamentos financeiros (custas/honorarios) e processos
ALTER TABLE contas_a_pagar
    ADD COLUMN processo_id VARCHAR(36) NULL,
    ADD INDEX idx_cp_processo (escritorio_id, processo_id),
    ADD CONSTRAINT fk_cp_processo FOREIGN KEY (processo_id) REFERENCES processos(id);

ALTER TABLE contas_a_receber
    ADD COLUMN processo_id VARCHAR(36) NULL,
    ADD INDEX idx_cr_processo (escritorio_id, processo_id),
    ADD CONSTRAINT fk_cr_processo FOREIGN KEY (processo_id) REFERENCES processos(id);
