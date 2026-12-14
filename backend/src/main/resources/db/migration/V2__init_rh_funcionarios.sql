-- =============================================================================
-- V2: Modulo RH & Funcionarios (Tipos de Vinculo, Departamentos, Cargos, etc.)
-- Banco: MySQL 8.4 (utf8mb4)
-- =============================================================================

CREATE TABLE tipos_vinculo (
    id              VARCHAR(36)  NOT NULL,
    escritorio_id   VARCHAR(36)  NOT NULL,
    codigo          VARCHAR(40)  NOT NULL,
    nome            VARCHAR(100) NOT NULL,
    gera_folha_clt  BOOLEAN      NOT NULL DEFAULT FALSE,
    exige_nf        BOOLEAN      NOT NULL DEFAULT FALSE,
    ativo           BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uq_tipos_vinculo_escritorio_codigo (escritorio_id, codigo),
    INDEX idx_tipos_vinculo_escritorio (escritorio_id),
    CONSTRAINT fk_tv_escritorio FOREIGN KEY (escritorio_id) REFERENCES escritorios(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE departamentos (
    id              VARCHAR(36)  NOT NULL,
    escritorio_id   VARCHAR(36)  NOT NULL,
    nome            VARCHAR(120) NOT NULL,
    descricao       VARCHAR(255) NULL,
    ativo           BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uq_departamentos_escritorio_nome (escritorio_id, nome),
    INDEX idx_departamentos_escritorio (escritorio_id),
    CONSTRAINT fk_dep_escritorio FOREIGN KEY (escritorio_id) REFERENCES escritorios(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE cargos (
    id              VARCHAR(36)  NOT NULL,
    escritorio_id   VARCHAR(36)  NOT NULL,
    nome            VARCHAR(120) NOT NULL,
    nivel           VARCHAR(40)  NULL,
    descricao       VARCHAR(255) NULL,
    ativo           BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uq_cargos_escritorio_nome (escritorio_id, nome),
    INDEX idx_cargos_escritorio (escritorio_id),
    CONSTRAINT fk_cargo_escritorio FOREIGN KEY (escritorio_id) REFERENCES escritorios(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE funcionarios (
    id                  VARCHAR(36)    NOT NULL,
    escritorio_id       VARCHAR(36)    NOT NULL,
    tipo_vinculo_id     VARCHAR(36)    NOT NULL,
    departamento_id     VARCHAR(36)    NULL,
    cargo_id            VARCHAR(36)    NULL,
    nome_completo       VARCHAR(180)   NOT NULL,
    cpf_cnpj            VARCHAR(18)    NOT NULL,
    rg                  VARCHAR(30)    NULL,
    data_nascimento     DATE           NULL,
    oab_numero          VARCHAR(30)    NULL,
    oab_uf              VARCHAR(2)     NULL,
    email_pessoal       VARCHAR(180)   NULL,
    telefone            VARCHAR(30)    NULL,
    data_admissao       DATE           NOT NULL,
    data_demissao       DATE           NULL,
    status              VARCHAR(30)    NOT NULL DEFAULT 'ATIVO',
    remuneracao_base    DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    dia_pagamento       INT            NULL,
    dados_bancarios     JSON           NULL,
    observacoes         TEXT           NULL,
    created_at          DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at          DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    deleted_at          DATETIME(6)    NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_funcionarios_escritorio_cpf_cnpj (escritorio_id, cpf_cnpj),
    INDEX idx_funcionarios_escritorio (escritorio_id),
    INDEX idx_funcionarios_tipo_vinculo (escritorio_id, tipo_vinculo_id),
    INDEX idx_funcionarios_status (escritorio_id, status),
    CONSTRAINT chk_func_status CHECK (status IN ('ATIVO', 'FERIAS', 'AFASTADO', 'DESLIGADO')),
    CONSTRAINT chk_func_dia_pag CHECK (dia_pagamento IS NULL OR (dia_pagamento BETWEEN 1 AND 31)),
    CONSTRAINT fk_func_escritorio FOREIGN KEY (escritorio_id) REFERENCES escritorios(id),
    CONSTRAINT fk_func_tipo_vinculo FOREIGN KEY (tipo_vinculo_id) REFERENCES tipos_vinculo(id),
    CONSTRAINT fk_func_departamento FOREIGN KEY (departamento_id) REFERENCES departamentos(id),
    CONSTRAINT fk_func_cargo FOREIGN KEY (cargo_id) REFERENCES cargos(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Vinculo opcional 1:1 entre usuario e funcionario (MySQL permite multiplos NULLs em UNIQUE)
ALTER TABLE usuarios
    ADD CONSTRAINT fk_usuarios_funcionario FOREIGN KEY (funcionario_id) REFERENCES funcionarios(id),
    ADD UNIQUE KEY uq_usuarios_escritorio_funcionario (escritorio_id, funcionario_id);

CREATE TABLE funcionario_documentos (
    id              VARCHAR(36)  NOT NULL,
    escritorio_id   VARCHAR(36)  NOT NULL,
    funcionario_id  VARCHAR(36)  NOT NULL,
    tipo_documento  VARCHAR(60)  NOT NULL,
    storage_key     VARCHAR(500) NOT NULL,
    data_validade   DATE         NULL,
    created_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    INDEX idx_func_docs_escritorio (escritorio_id, funcionario_id),
    CONSTRAINT fk_fdoc_escritorio FOREIGN KEY (escritorio_id) REFERENCES escritorios(id),
    CONSTRAINT fk_fdoc_funcionario FOREIGN KEY (funcionario_id) REFERENCES funcionarios(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE funcionario_historico_remuneracao (
    id              VARCHAR(36)    NOT NULL,
    escritorio_id   VARCHAR(36)    NOT NULL,
    funcionario_id  VARCHAR(36)    NOT NULL,
    cargo_id        VARCHAR(36)    NULL,
    valor_anterior  DECIMAL(15, 2) NOT NULL,
    valor_novo      DECIMAL(15, 2) NOT NULL,
    data_vigencia   DATE           NOT NULL,
    motivo          VARCHAR(255)   NULL,
    created_at      DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    INDEX idx_func_hist_rem_escritorio (escritorio_id, funcionario_id),
    CONSTRAINT fk_fhr_escritorio FOREIGN KEY (escritorio_id) REFERENCES escritorios(id),
    CONSTRAINT fk_fhr_funcionario FOREIGN KEY (funcionario_id) REFERENCES funcionarios(id) ON DELETE CASCADE,
    CONSTRAINT fk_fhr_cargo FOREIGN KEY (cargo_id) REFERENCES cargos(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE funcionario_ocorrencias_rh (
    id              VARCHAR(36)    NOT NULL,
    escritorio_id   VARCHAR(36)    NOT NULL,
    funcionario_id  VARCHAR(36)    NOT NULL,
    tipo            VARCHAR(40)    NOT NULL,
    data_inicio     DATE           NOT NULL,
    data_fim        DATE           NULL,
    valor_impacto   DECIMAL(15, 2) NULL,
    status          VARCHAR(30)    NOT NULL DEFAULT 'REGISTRADA',
    observacoes     TEXT           NULL,
    created_at      DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    INDEX idx_func_ocorr_escritorio (escritorio_id, funcionario_id),
    CONSTRAINT chk_foco_tipo CHECK (tipo IN ('FERIAS', 'ATESTADO', 'AFASTAMENTO', 'ADVERTENCIA', 'BONUS', 'OUTRO')),
    CONSTRAINT fk_foco_escritorio FOREIGN KEY (escritorio_id) REFERENCES escritorios(id),
    CONSTRAINT fk_foco_funcionario FOREIGN KEY (funcionario_id) REFERENCES funcionarios(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
