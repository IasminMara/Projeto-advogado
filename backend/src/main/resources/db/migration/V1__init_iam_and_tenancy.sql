-- =============================================================================
-- V1: Multi-Tenancy (Escritorios) + IAM (Usuarios, Grupos, Permissoes) + Audit
-- Banco: MySQL 8.4 (utf8mb4)
-- =============================================================================

CREATE TABLE escritorios (
    id              VARCHAR(36)  NOT NULL,
    razao_social    VARCHAR(200) NOT NULL,
    nome_fantasia   VARCHAR(200) NULL,
    cnpj            VARCHAR(18)  NOT NULL,
    oab_sociedade   VARCHAR(40)  NULL,
    plano           VARCHAR(40)  NOT NULL DEFAULT 'STARTER',
    status          VARCHAR(30)  NOT NULL DEFAULT 'ATIVO',
    created_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    deleted_at      DATETIME(6)  NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_escritorios_cnpj (cnpj)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Catalogo global de permissoes (sem escritorio_id)
CREATE TABLE permissoes (
    id          VARCHAR(36)  NOT NULL,
    codigo      VARCHAR(100) NOT NULL,
    modulo      VARCHAR(50)  NOT NULL,
    recurso     VARCHAR(50)  NOT NULL,
    acao        VARCHAR(50)  NOT NULL,
    descricao   VARCHAR(255) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_permissoes_codigo (codigo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE grupos (
    id              VARCHAR(36)  NOT NULL,
    escritorio_id   VARCHAR(36)  NOT NULL,
    nome            VARCHAR(100) NOT NULL,
    descricao       VARCHAR(255) NULL,
    sistema_padrao  BOOLEAN      NOT NULL DEFAULT FALSE,
    ativo           BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    deleted_at      DATETIME(6)  NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_grupos_escritorio_nome (escritorio_id, nome),
    INDEX idx_grupos_escritorio (escritorio_id),
    CONSTRAINT fk_grupos_escritorio FOREIGN KEY (escritorio_id) REFERENCES escritorios(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE grupo_permissoes (
    grupo_id        VARCHAR(36) NOT NULL,
    permissao_id    VARCHAR(36) NOT NULL,
    PRIMARY KEY (grupo_id, permissao_id),
    CONSTRAINT fk_gp_grupo FOREIGN KEY (grupo_id) REFERENCES grupos(id) ON DELETE CASCADE,
    CONSTRAINT fk_gp_permissao FOREIGN KEY (permissao_id) REFERENCES permissoes(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE usuarios (
    id              VARCHAR(36)  NOT NULL,
    escritorio_id   VARCHAR(36)  NOT NULL,
    funcionario_id  VARCHAR(36)  NULL,
    nome            VARCHAR(150) NOT NULL,
    email           VARCHAR(180) NOT NULL,
    senha_hash      VARCHAR(255) NOT NULL,
    ativo           BOOLEAN      NOT NULL DEFAULT TRUE,
    mfa_ativo       BOOLEAN      NOT NULL DEFAULT FALSE,
    ultimo_acesso   DATETIME(6)  NULL,
    created_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    deleted_at      DATETIME(6)  NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_usuarios_escritorio_email (escritorio_id, email),
    INDEX idx_usuarios_escritorio (escritorio_id),
    INDEX idx_usuarios_email (email),
    CONSTRAINT fk_usuarios_escritorio FOREIGN KEY (escritorio_id) REFERENCES escritorios(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE usuario_grupos (
    usuario_id      VARCHAR(36) NOT NULL,
    grupo_id        VARCHAR(36) NOT NULL,
    atribuido_em    DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (usuario_id, grupo_id),
    CONSTRAINT fk_ug_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id) ON DELETE CASCADE,
    CONSTRAINT fk_ug_grupo FOREIGN KEY (grupo_id) REFERENCES grupos(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE usuario_permissoes_override (
    id              VARCHAR(36) NOT NULL,
    escritorio_id   VARCHAR(36) NOT NULL,
    usuario_id      VARCHAR(36) NOT NULL,
    permissao_id    VARCHAR(36) NOT NULL,
    efeito          VARCHAR(10) NOT NULL,
    created_at      DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uq_usuario_permissao_override (usuario_id, permissao_id),
    INDEX idx_upo_escritorio (escritorio_id),
    CONSTRAINT chk_upo_efeito CHECK (efeito IN ('ALLOW', 'DENY')),
    CONSTRAINT fk_upo_escritorio FOREIGN KEY (escritorio_id) REFERENCES escritorios(id),
    CONSTRAINT fk_upo_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id) ON DELETE CASCADE,
    CONSTRAINT fk_upo_permissao FOREIGN KEY (permissao_id) REFERENCES permissoes(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE audit_logs (
    id              VARCHAR(36)  NOT NULL,
    escritorio_id   VARCHAR(36)  NOT NULL,
    usuario_id      VARCHAR(36)  NULL,
    entidade        VARCHAR(100) NOT NULL,
    entidade_id     VARCHAR(36)  NULL,
    acao            VARCHAR(50)  NOT NULL,
    dados_antes     JSON         NULL,
    dados_depois    JSON         NULL,
    ip              VARCHAR(64)  NULL,
    created_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    INDEX idx_audit_logs_escritorio_data (escritorio_id, created_at),
    CONSTRAINT fk_audit_escritorio FOREIGN KEY (escritorio_id) REFERENCES escritorios(id),
    CONSTRAINT fk_audit_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =============================================================================
-- Seed do catalogo global de permissoes (todos os modulos do roadmap)
-- =============================================================================
INSERT INTO permissoes (id, codigo, modulo, recurso, acao, descricao) VALUES
    -- IAM
    ('10000000-0000-0000-0000-000000000001', 'USUARIO:LER',           'IAM', 'USUARIO',      'LER',      'Visualizar usuarios do escritorio'),
    ('10000000-0000-0000-0000-000000000002', 'USUARIO:CRIAR',         'IAM', 'USUARIO',      'CRIAR',    'Criar novos usuarios no escritorio'),
    ('10000000-0000-0000-0000-000000000003', 'USUARIO:EDITAR',        'IAM', 'USUARIO',      'EDITAR',   'Editar usuarios e atribuir grupos'),
    ('10000000-0000-0000-0000-000000000004', 'USUARIO:DESATIVAR',     'IAM', 'USUARIO',      'DESATIVAR','Ativar ou desativar usuarios'),
    ('10000000-0000-0000-0000-000000000005', 'GRUPO:LER',             'IAM', 'GRUPO',        'LER',      'Visualizar grupos e permissoes'),
    ('10000000-0000-0000-0000-000000000006', 'GRUPO:GERENCIAR',       'IAM', 'GRUPO',        'GERENCIAR','Criar, editar e remover grupos de permissao'),

    -- RH & Funcionarios
    ('20000000-0000-0000-0000-000000000001', 'FUNCIONARIO:LER',       'RH',  'FUNCIONARIO',  'LER',      'Visualizar cadastro de funcionarios'),
    ('20000000-0000-0000-0000-000000000002', 'FUNCIONARIO:CRIAR',     'RH',  'FUNCIONARIO',  'CRIAR',    'Cadastrar novos funcionarios (CLT, PJ, socio, etc.)'),
    ('20000000-0000-0000-0000-000000000003', 'FUNCIONARIO:EDITAR',    'RH',  'FUNCIONARIO',  'EDITAR',   'Atualizar dados de funcionarios'),
    ('20000000-0000-0000-0000-000000000004', 'FUNCIONARIO:DESLIGAR',  'RH',  'FUNCIONARIO',  'DESLIGAR', 'Registrar desligamento de funcionarios'),
    ('20000000-0000-0000-0000-000000000005', 'RH:VER_REMUNERACAO',    'RH',  'REMUNERACAO',  'LER',      'Visualizar salarios e historico de remuneracao'),
    ('20000000-0000-0000-0000-000000000006', 'RH:GERENCIAR_ESTRUTURA','RH',  'ESTRUTURA',    'GERENCIAR','Gerenciar tipos de vinculo, departamentos e cargos'),

    -- Clientes & Contratos
    ('30000000-0000-0000-0000-000000000001', 'CLIENTE:LER',           'CLIENTES',  'CLIENTE',  'LER',      'Visualizar clientes'),
    ('30000000-0000-0000-0000-000000000002', 'CLIENTE:GERENCIAR',     'CLIENTES',  'CLIENTE',  'GERENCIAR','Criar e editar clientes'),
    ('30000000-0000-0000-0000-000000000003', 'CONTRATO:LER',          'CONTRATOS', 'CONTRATO', 'LER',      'Visualizar contratos e parcelas'),
    ('30000000-0000-0000-0000-000000000004', 'CONTRATO:GERENCIAR',    'CONTRATOS', 'CONTRATO', 'GERENCIAR','Criar, editar e encerrar contratos'),

    -- Financeiro (Contas a Pagar & Fluxo de Caixa)
    ('40000000-0000-0000-0000-000000000001', 'CONTAS_PAGAR:LER',      'FINANCEIRO','CONTAS_PAGAR','LER',      'Visualizar contas a pagar'),
    ('40000000-0000-0000-0000-000000000002', 'CONTAS_PAGAR:LANCAR',   'FINANCEIRO','CONTAS_PAGAR','LANCAR',   'Lancar e editar contas a pagar'),
    ('40000000-0000-0000-0000-000000000003', 'CONTAS_PAGAR:BAIXAR',   'FINANCEIRO','CONTAS_PAGAR','BAIXAR',   'Efetuar baixa/pagamento de contas a pagar'),
    ('40000000-0000-0000-0000-000000000004', 'FLUXO_CAIXA:LER',       'FINANCEIRO','FLUXO_CAIXA', 'LER',      'Visualizar fluxo de caixa realizado e projetado'),
    ('40000000-0000-0000-0000-000000000005', 'FLUXO_CAIXA:GERENCIAR', 'FINANCEIRO','FLUXO_CAIXA', 'GERENCIAR','Gerenciar contas bancarias, categorias e movimentacoes'),

    -- Processos Juridicos
    ('50000000-0000-0000-0000-000000000001', 'PROCESSO:LER',          'PROCESSOS', 'PROCESSO', 'LER',      'Visualizar processos, andamentos e prazos'),
    ('50000000-0000-0000-0000-000000000002', 'PROCESSO:CRIAR',        'PROCESSOS', 'PROCESSO', 'CRIAR',    'Cadastrar novos processos'),
    ('50000000-0000-0000-0000-000000000003', 'PROCESSO:EDITAR',       'PROCESSOS', 'PROCESSO', 'EDITAR',   'Editar processos, registrar andamentos e prazos'),
    ('50000000-0000-0000-0000-000000000004', 'PROCESSO:EXCLUIR',      'PROCESSOS', 'PROCESSO', 'EXCLUIR',  'Arquivar ou excluir processos');
