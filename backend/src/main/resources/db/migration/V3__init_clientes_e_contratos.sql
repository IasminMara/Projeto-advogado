-- =============================================================================
-- V3: Modulo Clientes & Contratos (Clientes PF/PJ, Contratos e Parcelas)
-- Banco: MySQL 8.4 (utf8mb4)
-- =============================================================================

CREATE TABLE clientes (
    id                  VARCHAR(36)  NOT NULL,
    escritorio_id       VARCHAR(36)  NOT NULL,
    tipo_pessoa         VARCHAR(2)   NOT NULL,
    nome_razao_social   VARCHAR(200) NOT NULL,
    nome_fantasia       VARCHAR(200) NULL,
    cpf_cnpj            VARCHAR(18)  NOT NULL,
    email               VARCHAR(180) NULL,
    telefone            VARCHAR(30)  NULL,
    endereco            JSON         NULL,
    responsavel_id      VARCHAR(36)  NULL,
    status              VARCHAR(30)  NOT NULL DEFAULT 'ATIVO',
    observacoes         TEXT         NULL,
    created_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    deleted_at          DATETIME(6)  NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_clientes_escritorio_cpf_cnpj (escritorio_id, cpf_cnpj),
    INDEX idx_clientes_escritorio (escritorio_id),
    INDEX idx_clientes_status (escritorio_id, status),
    CONSTRAINT chk_clientes_tipo_pessoa CHECK (tipo_pessoa IN ('PF', 'PJ')),
    CONSTRAINT chk_clientes_status CHECK (status IN ('PROSPECTO', 'ATIVO', 'INATIVO')),
    CONSTRAINT fk_clientes_escritorio FOREIGN KEY (escritorio_id) REFERENCES escritorios(id),
    CONSTRAINT fk_clientes_responsavel FOREIGN KEY (responsavel_id) REFERENCES funcionarios(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE contratos (
    id                      VARCHAR(36)    NOT NULL,
    escritorio_id           VARCHAR(36)    NOT NULL,
    numero_contrato         VARCHAR(60)    NOT NULL,
    tipo_contrato           VARCHAR(40)    NOT NULL,
    cliente_id              VARCHAR(36)    NULL,
    funcionario_id          VARCHAR(36)    NULL,
    titulo                  VARCHAR(200)   NOT NULL,
    objeto                  TEXT           NULL,
    modalidade_cobranca     VARCHAR(30)    NOT NULL,
    valor_total             DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    percentual_exito        DECIMAL(5, 2)  NULL,
    data_inicio             DATE           NOT NULL,
    data_fim                DATE           NULL,
    renovacao_automatica    BOOLEAN        NOT NULL DEFAULT FALSE,
    status                  VARCHAR(30)    NOT NULL DEFAULT 'ATIVO',
    documento_storage_key   VARCHAR(500)   NULL,
    observacoes             TEXT           NULL,
    created_at              DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at              DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    deleted_at              DATETIME(6)    NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_contratos_escritorio_numero (escritorio_id, numero_contrato),
    INDEX idx_contratos_escritorio (escritorio_id),
    INDEX idx_contratos_cliente (escritorio_id, cliente_id),
    INDEX idx_contratos_status (escritorio_id, status),
    CONSTRAINT chk_contratos_tipo CHECK (tipo_contrato IN ('HONORARIOS_CLIENTE', 'FORNECEDOR_SERVICO', 'PRESTACAO_TERCEIRO_PJ', 'CORRESPONDENTE')),
    CONSTRAINT chk_contratos_modalidade CHECK (modalidade_cobranca IN ('FIXO_MENSAL', 'EXITO', 'POR_HORA', 'PARCELADO', 'MISTO')),
    CONSTRAINT chk_contratos_status CHECK (status IN ('RASCUNHO', 'EM_ASSINATURA', 'ATIVO', 'SUSPENSO', 'ENCERRADO', 'CANCELADO')),
    CONSTRAINT fk_contratos_escritorio FOREIGN KEY (escritorio_id) REFERENCES escritorios(id),
    CONSTRAINT fk_contratos_cliente FOREIGN KEY (cliente_id) REFERENCES clientes(id),
    CONSTRAINT fk_contratos_funcionario FOREIGN KEY (funcionario_id) REFERENCES funcionarios(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE contrato_parcelas (
    id                  VARCHAR(36)    NOT NULL,
    escritorio_id       VARCHAR(36)    NOT NULL,
    contrato_id         VARCHAR(36)    NOT NULL,
    numero_parcela      INT            NOT NULL,
    data_vencimento     DATE           NOT NULL,
    valor               DECIMAL(15, 2) NOT NULL,
    status              VARCHAR(30)    NOT NULL DEFAULT 'PREVISTA',
    created_at          DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at          DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uq_contrato_parcela_num (contrato_id, numero_parcela),
    INDEX idx_parcelas_escritorio (escritorio_id),
    INDEX idx_parcelas_vencimento (escritorio_id, data_vencimento),
    CONSTRAINT chk_parcelas_status CHECK (status IN ('PREVISTA', 'FATURADA', 'PAGA', 'CANCELADA')),
    CONSTRAINT fk_parcelas_escritorio FOREIGN KEY (escritorio_id) REFERENCES escritorios(id),
    CONSTRAINT fk_parcelas_contrato FOREIGN KEY (contrato_id) REFERENCES contratos(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
