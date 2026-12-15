-- =============================================================================
-- V7: Padronizacao 100% Portugues + Autoria Completa (Quem CRIOU, ALTEROU,
--     APAGOU) e IP em TODAS as 29 tabelas existentes (conforme MER v2)
-- Banco: MySQL 8.4 (utf8mb4)
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 1. DOMINIO ACESSO, SEGURANCA E AUDITORIA
-- -----------------------------------------------------------------------------

-- 1.1 escritorios
UPDATE escritorios SET plano = 'INICIAL' WHERE plano = 'STARTER';

ALTER TABLE escritorios
    MODIFY COLUMN plano VARCHAR(40) NOT NULL DEFAULT 'INICIAL',
    RENAME COLUMN created_at TO criado_em,
    RENAME COLUMN updated_at TO atualizado_em,
    RENAME COLUMN deleted_at TO excluido_em,
    ADD COLUMN criado_por_id     VARCHAR(36) NULL,
    ADD COLUMN ip_criacao        VARCHAR(64) NULL,
    ADD COLUMN atualizado_por_id VARCHAR(36) NULL,
    ADD COLUMN ip_atualizacao    VARCHAR(64) NULL,
    ADD COLUMN excluido_por_id   VARCHAR(36) NULL,
    ADD COLUMN ip_exclusao       VARCHAR(64) NULL,
    ADD CONSTRAINT fk_esc_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    ADD CONSTRAINT fk_esc_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    ADD CONSTRAINT fk_esc_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id);

-- 1.2 permissoes
ALTER TABLE permissoes
    ADD COLUMN criado_em         DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    ADD COLUMN criado_por_id     VARCHAR(36) NULL,
    ADD COLUMN ip_criacao        VARCHAR(64) NULL,
    ADD COLUMN atualizado_em     DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    ADD COLUMN atualizado_por_id VARCHAR(36) NULL,
    ADD COLUMN ip_atualizacao    VARCHAR(64) NULL,
    ADD COLUMN excluido_em       DATETIME(6) NULL,
    ADD COLUMN excluido_por_id   VARCHAR(36) NULL,
    ADD COLUMN ip_exclusao       VARCHAR(64) NULL,
    ADD CONSTRAINT fk_perm_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    ADD CONSTRAINT fk_perm_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    ADD CONSTRAINT fk_perm_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id);

-- 1.3 grupos
ALTER TABLE grupos
    RENAME COLUMN created_at TO criado_em,
    RENAME COLUMN updated_at TO atualizado_em,
    RENAME COLUMN deleted_at TO excluido_em,
    ADD COLUMN criado_por_id     VARCHAR(36) NULL,
    ADD COLUMN ip_criacao        VARCHAR(64) NULL,
    ADD COLUMN atualizado_por_id VARCHAR(36) NULL,
    ADD COLUMN ip_atualizacao    VARCHAR(64) NULL,
    ADD COLUMN excluido_por_id   VARCHAR(36) NULL,
    ADD COLUMN ip_exclusao       VARCHAR(64) NULL,
    ADD CONSTRAINT fk_grp_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    ADD CONSTRAINT fk_grp_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    ADD CONSTRAINT fk_grp_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id);

-- 1.4 grupo_permissoes (passa a ter id UUID PK + escritorio_id + 9 colunas de autoria/IP)
ALTER TABLE grupo_permissoes
    ADD UNIQUE KEY uq_gp_grupo_permissao (grupo_id, permissao_id),
    ADD INDEX idx_gp_permissao (permissao_id),
    ADD COLUMN id VARCHAR(36) NULL FIRST,
    ADD COLUMN escritorio_id VARCHAR(36) NULL;

UPDATE grupo_permissoes gp
JOIN grupos g ON g.id = gp.grupo_id
SET gp.id = CONCAT(
        SUBSTR(MD5(CONCAT(gp.grupo_id, ':', gp.permissao_id)), 1, 8), '-',
        SUBSTR(MD5(CONCAT(gp.grupo_id, ':', gp.permissao_id)), 9, 4), '-',
        SUBSTR(MD5(CONCAT(gp.grupo_id, ':', gp.permissao_id)), 13, 4), '-',
        SUBSTR(MD5(CONCAT(gp.grupo_id, ':', gp.permissao_id)), 17, 4), '-',
        SUBSTR(MD5(CONCAT(gp.grupo_id, ':', gp.permissao_id)), 21, 12)
    ),
    gp.escritorio_id = g.escritorio_id
WHERE gp.id IS NULL;

ALTER TABLE grupo_permissoes
    MODIFY COLUMN id VARCHAR(36) NOT NULL,
    DROP PRIMARY KEY,
    ADD PRIMARY KEY (id),
    ADD COLUMN criado_em         DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    ADD COLUMN criado_por_id     VARCHAR(36) NULL,
    ADD COLUMN ip_criacao        VARCHAR(64) NULL,
    ADD COLUMN atualizado_em     DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    ADD COLUMN atualizado_por_id VARCHAR(36) NULL,
    ADD COLUMN ip_atualizacao    VARCHAR(64) NULL,
    ADD COLUMN excluido_em       DATETIME(6) NULL,
    ADD COLUMN excluido_por_id   VARCHAR(36) NULL,
    ADD COLUMN ip_exclusao       VARCHAR(64) NULL,
    ADD CONSTRAINT fk_gp_escritorio     FOREIGN KEY (escritorio_id)     REFERENCES escritorios(id),
    ADD CONSTRAINT fk_gp_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    ADD CONSTRAINT fk_gp_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    ADD CONSTRAINT fk_gp_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id);

-- 1.5 usuarios
ALTER TABLE usuarios
    RENAME COLUMN senha_hash TO senha_criptografada,
    RENAME COLUMN mfa_ativo TO autenticacao_dois_fatores,
    RENAME COLUMN created_at TO criado_em,
    RENAME COLUMN updated_at TO atualizado_em,
    RENAME COLUMN deleted_at TO excluido_em,
    ADD COLUMN criado_por_id     VARCHAR(36) NULL,
    ADD COLUMN ip_criacao        VARCHAR(64) NULL,
    ADD COLUMN atualizado_por_id VARCHAR(36) NULL,
    ADD COLUMN ip_atualizacao    VARCHAR(64) NULL,
    ADD COLUMN excluido_por_id   VARCHAR(36) NULL,
    ADD COLUMN ip_exclusao       VARCHAR(64) NULL,
    ADD CONSTRAINT fk_usr_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    ADD CONSTRAINT fk_usr_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    ADD CONSTRAINT fk_usr_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id);

-- 1.6 usuario_grupos (passa a ter id UUID PK + escritorio_id + 9 colunas de autoria/IP)
ALTER TABLE usuario_grupos
    ADD UNIQUE KEY uq_ug_usuario_grupo (usuario_id, grupo_id),
    ADD INDEX idx_ug_grupo (grupo_id),
    ADD COLUMN id VARCHAR(36) NULL FIRST,
    ADD COLUMN escritorio_id VARCHAR(36) NULL;

UPDATE usuario_grupos ug
JOIN usuarios u ON u.id = ug.usuario_id
SET ug.id = CONCAT(
        SUBSTR(MD5(CONCAT(ug.usuario_id, ':', ug.grupo_id)), 1, 8), '-',
        SUBSTR(MD5(CONCAT(ug.usuario_id, ':', ug.grupo_id)), 9, 4), '-',
        SUBSTR(MD5(CONCAT(ug.usuario_id, ':', ug.grupo_id)), 13, 4), '-',
        SUBSTR(MD5(CONCAT(ug.usuario_id, ':', ug.grupo_id)), 17, 4), '-',
        SUBSTR(MD5(CONCAT(ug.usuario_id, ':', ug.grupo_id)), 21, 12)
    ),
    ug.escritorio_id = u.escritorio_id
WHERE ug.id IS NULL;

ALTER TABLE usuario_grupos
    MODIFY COLUMN id VARCHAR(36) NOT NULL,
    DROP PRIMARY KEY,
    ADD PRIMARY KEY (id),
    RENAME COLUMN atribuido_em TO criado_em,
    ADD COLUMN criado_por_id     VARCHAR(36) NULL,
    ADD COLUMN ip_criacao        VARCHAR(64) NULL,
    ADD COLUMN atualizado_em     DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    ADD COLUMN atualizado_por_id VARCHAR(36) NULL,
    ADD COLUMN ip_atualizacao    VARCHAR(64) NULL,
    ADD COLUMN excluido_em       DATETIME(6) NULL,
    ADD COLUMN excluido_por_id   VARCHAR(36) NULL,
    ADD COLUMN ip_exclusao       VARCHAR(64) NULL,
    ADD CONSTRAINT fk_ug_escritorio     FOREIGN KEY (escritorio_id)     REFERENCES escritorios(id),
    ADD CONSTRAINT fk_ug_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    ADD CONSTRAINT fk_ug_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    ADD CONSTRAINT fk_ug_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id);

-- 1.7 usuario_permissoes_override -> usuario_permissoes_excecao (ALLOW/DENY -> PERMITIR/NEGAR)
RENAME TABLE usuario_permissoes_override TO usuario_permissoes_excecao;

ALTER TABLE usuario_permissoes_excecao
    DROP CHECK chk_upo_efeito;

UPDATE usuario_permissoes_excecao SET efeito = 'PERMITIR' WHERE efeito = 'ALLOW';
UPDATE usuario_permissoes_excecao SET efeito = 'NEGAR'    WHERE efeito = 'DENY';

ALTER TABLE usuario_permissoes_excecao
    RENAME COLUMN created_at TO criado_em,
    ADD COLUMN criado_por_id     VARCHAR(36) NULL,
    ADD COLUMN ip_criacao        VARCHAR(64) NULL,
    ADD COLUMN atualizado_em     DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    ADD COLUMN atualizado_por_id VARCHAR(36) NULL,
    ADD COLUMN ip_atualizacao    VARCHAR(64) NULL,
    ADD COLUMN excluido_em       DATETIME(6) NULL,
    ADD COLUMN excluido_por_id   VARCHAR(36) NULL,
    ADD COLUMN ip_exclusao       VARCHAR(64) NULL,
    ADD CONSTRAINT chk_upe_efeito        CHECK (efeito IN ('PERMITIR', 'NEGAR')),
    ADD CONSTRAINT fk_upe_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    ADD CONSTRAINT fk_upe_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    ADD CONSTRAINT fk_upe_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id);

-- 1.8 audit_logs -> registros_auditoria
RENAME TABLE audit_logs TO registros_auditoria;

ALTER TABLE registros_auditoria
    RENAME COLUMN created_at TO criado_em,
    RENAME COLUMN ip TO ip_criacao,
    ADD COLUMN criado_por_id     VARCHAR(36) NULL,
    ADD COLUMN atualizado_em     DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    ADD COLUMN atualizado_por_id VARCHAR(36) NULL,
    ADD COLUMN ip_atualizacao    VARCHAR(64) NULL,
    ADD COLUMN excluido_em       DATETIME(6) NULL,
    ADD COLUMN excluido_por_id   VARCHAR(36) NULL,
    ADD COLUMN ip_exclusao       VARCHAR(64) NULL,
    ADD CONSTRAINT fk_aud_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    ADD CONSTRAINT fk_aud_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    ADD CONSTRAINT fk_aud_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id);

UPDATE registros_auditoria SET criado_por_id = usuario_id WHERE criado_por_id IS NULL;

-- -----------------------------------------------------------------------------
-- 2. DOMINIO RECURSOS HUMANOS (RH)
-- -----------------------------------------------------------------------------

-- 2.1 tipos_vinculo
ALTER TABLE tipos_vinculo
    RENAME COLUMN created_at TO criado_em,
    RENAME COLUMN updated_at TO atualizado_em,
    ADD COLUMN criado_por_id     VARCHAR(36) NULL,
    ADD COLUMN ip_criacao        VARCHAR(64) NULL,
    ADD COLUMN atualizado_por_id VARCHAR(36) NULL,
    ADD COLUMN ip_atualizacao    VARCHAR(64) NULL,
    ADD COLUMN excluido_em       DATETIME(6) NULL,
    ADD COLUMN excluido_por_id   VARCHAR(36) NULL,
    ADD COLUMN ip_exclusao       VARCHAR(64) NULL,
    ADD CONSTRAINT fk_tv_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    ADD CONSTRAINT fk_tv_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    ADD CONSTRAINT fk_tv_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id);

-- 2.2 departamentos
ALTER TABLE departamentos
    RENAME COLUMN created_at TO criado_em,
    RENAME COLUMN updated_at TO atualizado_em,
    ADD COLUMN criado_por_id     VARCHAR(36) NULL,
    ADD COLUMN ip_criacao        VARCHAR(64) NULL,
    ADD COLUMN atualizado_por_id VARCHAR(36) NULL,
    ADD COLUMN ip_atualizacao    VARCHAR(64) NULL,
    ADD COLUMN excluido_em       DATETIME(6) NULL,
    ADD COLUMN excluido_por_id   VARCHAR(36) NULL,
    ADD COLUMN ip_exclusao       VARCHAR(64) NULL,
    ADD CONSTRAINT fk_dep_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    ADD CONSTRAINT fk_dep_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    ADD CONSTRAINT fk_dep_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id);

-- 2.3 cargos
ALTER TABLE cargos
    RENAME COLUMN created_at TO criado_em,
    RENAME COLUMN updated_at TO atualizado_em,
    ADD COLUMN criado_por_id     VARCHAR(36) NULL,
    ADD COLUMN ip_criacao        VARCHAR(64) NULL,
    ADD COLUMN atualizado_por_id VARCHAR(36) NULL,
    ADD COLUMN ip_atualizacao    VARCHAR(64) NULL,
    ADD COLUMN excluido_em       DATETIME(6) NULL,
    ADD COLUMN excluido_por_id   VARCHAR(36) NULL,
    ADD COLUMN ip_exclusao       VARCHAR(64) NULL,
    ADD CONSTRAINT fk_crg_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    ADD CONSTRAINT fk_crg_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    ADD CONSTRAINT fk_crg_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id);

-- 2.4 funcionarios
ALTER TABLE funcionarios
    RENAME COLUMN created_at TO criado_em,
    RENAME COLUMN updated_at TO atualizado_em,
    RENAME COLUMN deleted_at TO excluido_em,
    ADD COLUMN criado_por_id     VARCHAR(36) NULL,
    ADD COLUMN ip_criacao        VARCHAR(64) NULL,
    ADD COLUMN atualizado_por_id VARCHAR(36) NULL,
    ADD COLUMN ip_atualizacao    VARCHAR(64) NULL,
    ADD COLUMN excluido_por_id   VARCHAR(36) NULL,
    ADD COLUMN ip_exclusao       VARCHAR(64) NULL,
    ADD CONSTRAINT fk_func_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    ADD CONSTRAINT fk_func_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    ADD CONSTRAINT fk_func_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id);

-- 2.5 funcionario_documentos
ALTER TABLE funcionario_documentos
    RENAME COLUMN storage_key TO chave_arquivo,
    RENAME COLUMN created_at TO criado_em,
    ADD COLUMN criado_por_id     VARCHAR(36) NULL,
    ADD COLUMN ip_criacao        VARCHAR(64) NULL,
    ADD COLUMN atualizado_em     DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    ADD COLUMN atualizado_por_id VARCHAR(36) NULL,
    ADD COLUMN ip_atualizacao    VARCHAR(64) NULL,
    ADD COLUMN excluido_em       DATETIME(6) NULL,
    ADD COLUMN excluido_por_id   VARCHAR(36) NULL,
    ADD COLUMN ip_exclusao       VARCHAR(64) NULL,
    ADD CONSTRAINT fk_fdoc_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    ADD CONSTRAINT fk_fdoc_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    ADD CONSTRAINT fk_fdoc_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id);

-- 2.6 funcionario_historico_remuneracao
ALTER TABLE funcionario_historico_remuneracao
    RENAME COLUMN created_at TO criado_em,
    ADD COLUMN criado_por_id     VARCHAR(36) NULL,
    ADD COLUMN ip_criacao        VARCHAR(64) NULL,
    ADD COLUMN atualizado_em     DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    ADD COLUMN atualizado_por_id VARCHAR(36) NULL,
    ADD COLUMN ip_atualizacao    VARCHAR(64) NULL,
    ADD COLUMN excluido_em       DATETIME(6) NULL,
    ADD COLUMN excluido_por_id   VARCHAR(36) NULL,
    ADD COLUMN ip_exclusao       VARCHAR(64) NULL,
    ADD CONSTRAINT fk_fhr_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    ADD CONSTRAINT fk_fhr_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    ADD CONSTRAINT fk_fhr_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id);

-- 2.7 funcionario_ocorrencias_rh
ALTER TABLE funcionario_ocorrencias_rh
    RENAME COLUMN created_at TO criado_em,
    RENAME COLUMN updated_at TO atualizado_em,
    ADD COLUMN criado_por_id     VARCHAR(36) NULL,
    ADD COLUMN ip_criacao        VARCHAR(64) NULL,
    ADD COLUMN atualizado_por_id VARCHAR(36) NULL,
    ADD COLUMN ip_atualizacao    VARCHAR(64) NULL,
    ADD COLUMN excluido_em       DATETIME(6) NULL,
    ADD COLUMN excluido_por_id   VARCHAR(36) NULL,
    ADD COLUMN ip_exclusao       VARCHAR(64) NULL,
    ADD CONSTRAINT fk_foco_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    ADD CONSTRAINT fk_foco_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    ADD CONSTRAINT fk_foco_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id);

-- -----------------------------------------------------------------------------
-- 3. DOMINIO JURIDICO (CLIENTES, CONTRATOS E PROCESSOS)
-- -----------------------------------------------------------------------------

-- 3.1 clientes
ALTER TABLE clientes
    RENAME COLUMN created_at TO criado_em,
    RENAME COLUMN updated_at TO atualizado_em,
    RENAME COLUMN deleted_at TO excluido_em,
    ADD COLUMN criado_por_id     VARCHAR(36) NULL,
    ADD COLUMN ip_criacao        VARCHAR(64) NULL,
    ADD COLUMN atualizado_por_id VARCHAR(36) NULL,
    ADD COLUMN ip_atualizacao    VARCHAR(64) NULL,
    ADD COLUMN excluido_por_id   VARCHAR(36) NULL,
    ADD COLUMN ip_exclusao       VARCHAR(64) NULL,
    ADD CONSTRAINT fk_cli_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    ADD CONSTRAINT fk_cli_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    ADD CONSTRAINT fk_cli_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id);

-- 3.2 contratos
ALTER TABLE contratos
    RENAME COLUMN documento_storage_key TO chave_documento,
    RENAME COLUMN created_at TO criado_em,
    RENAME COLUMN updated_at TO atualizado_em,
    RENAME COLUMN deleted_at TO excluido_em,
    ADD COLUMN criado_por_id     VARCHAR(36) NULL,
    ADD COLUMN ip_criacao        VARCHAR(64) NULL,
    ADD COLUMN atualizado_por_id VARCHAR(36) NULL,
    ADD COLUMN ip_atualizacao    VARCHAR(64) NULL,
    ADD COLUMN excluido_por_id   VARCHAR(36) NULL,
    ADD COLUMN ip_exclusao       VARCHAR(64) NULL,
    ADD CONSTRAINT fk_ctr_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    ADD CONSTRAINT fk_ctr_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    ADD CONSTRAINT fk_ctr_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id);

-- 3.3 contrato_parcelas
ALTER TABLE contrato_parcelas
    RENAME COLUMN created_at TO criado_em,
    RENAME COLUMN updated_at TO atualizado_em,
    ADD COLUMN criado_por_id     VARCHAR(36) NULL,
    ADD COLUMN ip_criacao        VARCHAR(64) NULL,
    ADD COLUMN atualizado_por_id VARCHAR(36) NULL,
    ADD COLUMN ip_atualizacao    VARCHAR(64) NULL,
    ADD COLUMN excluido_em       DATETIME(6) NULL,
    ADD COLUMN excluido_por_id   VARCHAR(36) NULL,
    ADD COLUMN ip_exclusao       VARCHAR(64) NULL,
    ADD CONSTRAINT fk_parc_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    ADD CONSTRAINT fk_parc_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    ADD CONSTRAINT fk_parc_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id);

-- 3.4 processos
ALTER TABLE processos
    RENAME COLUMN created_at TO criado_em,
    RENAME COLUMN updated_at TO atualizado_em,
    RENAME COLUMN deleted_at TO excluido_em,
    ADD COLUMN criado_por_id     VARCHAR(36) NULL,
    ADD COLUMN ip_criacao        VARCHAR(64) NULL,
    ADD COLUMN atualizado_por_id VARCHAR(36) NULL,
    ADD COLUMN ip_atualizacao    VARCHAR(64) NULL,
    ADD COLUMN excluido_por_id   VARCHAR(36) NULL,
    ADD COLUMN ip_exclusao       VARCHAR(64) NULL,
    ADD CONSTRAINT fk_proc_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    ADD CONSTRAINT fk_proc_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    ADD CONSTRAINT fk_proc_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id);

-- 3.5 processo_partes
ALTER TABLE processo_partes
    RENAME COLUMN created_at TO criado_em,
    RENAME COLUMN updated_at TO atualizado_em,
    ADD COLUMN criado_por_id     VARCHAR(36) NULL,
    ADD COLUMN ip_criacao        VARCHAR(64) NULL,
    ADD COLUMN atualizado_por_id VARCHAR(36) NULL,
    ADD COLUMN ip_atualizacao    VARCHAR(64) NULL,
    ADD COLUMN excluido_em       DATETIME(6) NULL,
    ADD COLUMN excluido_por_id   VARCHAR(36) NULL,
    ADD COLUMN ip_exclusao       VARCHAR(64) NULL,
    ADD CONSTRAINT fk_pp_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    ADD CONSTRAINT fk_pp_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    ADD CONSTRAINT fk_pp_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id);

-- 3.6 processo_andamentos (origem TRIBUNAL_SYNC -> SINCRONIZACAO_TRIBUNAL; criado_por_usuario_id -> criado_por_id)
ALTER TABLE processo_andamentos
    DROP CHECK chk_pa_origem;

UPDATE processo_andamentos
SET origem = 'SINCRONIZACAO_TRIBUNAL'
WHERE origem = 'TRIBUNAL_SYNC';

ALTER TABLE processo_andamentos
    RENAME COLUMN criado_por_usuario_id TO criado_por_id;

ALTER TABLE processo_andamentos
    RENAME COLUMN created_at TO criado_em,
    RENAME COLUMN updated_at TO atualizado_em,
    ADD COLUMN ip_criacao        VARCHAR(64) NULL,
    ADD COLUMN atualizado_por_id VARCHAR(36) NULL,
    ADD COLUMN ip_atualizacao    VARCHAR(64) NULL,
    ADD COLUMN excluido_em       DATETIME(6) NULL,
    ADD COLUMN excluido_por_id   VARCHAR(36) NULL,
    ADD COLUMN ip_exclusao       VARCHAR(64) NULL,
    ADD CONSTRAINT chk_pa_origem        CHECK (origem IN ('MANUAL', 'SINCRONIZACAO_TRIBUNAL')),
    ADD CONSTRAINT fk_pa_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    ADD CONSTRAINT fk_pa_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id);

-- 3.7 processo_prazos
ALTER TABLE processo_prazos
    RENAME COLUMN created_at TO criado_em,
    RENAME COLUMN updated_at TO atualizado_em,
    ADD COLUMN criado_por_id     VARCHAR(36) NULL,
    ADD COLUMN ip_criacao        VARCHAR(64) NULL,
    ADD COLUMN atualizado_por_id VARCHAR(36) NULL,
    ADD COLUMN ip_atualizacao    VARCHAR(64) NULL,
    ADD COLUMN excluido_em       DATETIME(6) NULL,
    ADD COLUMN excluido_por_id   VARCHAR(36) NULL,
    ADD COLUMN ip_exclusao       VARCHAR(64) NULL,
    ADD CONSTRAINT fk_ppr_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    ADD CONSTRAINT fk_ppr_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    ADD CONSTRAINT fk_ppr_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id);

-- -----------------------------------------------------------------------------
-- 4. DOMINIO FINANCEIRO
-- -----------------------------------------------------------------------------

-- 4.1 fornecedores
ALTER TABLE fornecedores
    RENAME COLUMN created_at TO criado_em,
    RENAME COLUMN updated_at TO atualizado_em,
    RENAME COLUMN deleted_at TO excluido_em,
    ADD COLUMN criado_por_id     VARCHAR(36) NULL,
    ADD COLUMN ip_criacao        VARCHAR(64) NULL,
    ADD COLUMN atualizado_por_id VARCHAR(36) NULL,
    ADD COLUMN ip_atualizacao    VARCHAR(64) NULL,
    ADD COLUMN excluido_por_id   VARCHAR(36) NULL,
    ADD COLUMN ip_exclusao       VARCHAR(64) NULL,
    ADD CONSTRAINT fk_forn_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    ADD CONSTRAINT fk_forn_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    ADD CONSTRAINT fk_forn_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id);

-- 4.2 contas_bancarias
ALTER TABLE contas_bancarias
    RENAME COLUMN created_at TO criado_em,
    RENAME COLUMN updated_at TO atualizado_em,
    ADD COLUMN criado_por_id     VARCHAR(36) NULL,
    ADD COLUMN ip_criacao        VARCHAR(64) NULL,
    ADD COLUMN atualizado_por_id VARCHAR(36) NULL,
    ADD COLUMN ip_atualizacao    VARCHAR(64) NULL,
    ADD COLUMN excluido_em       DATETIME(6) NULL,
    ADD COLUMN excluido_por_id   VARCHAR(36) NULL,
    ADD COLUMN ip_exclusao       VARCHAR(64) NULL,
    ADD CONSTRAINT fk_cb_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    ADD CONSTRAINT fk_cb_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    ADD CONSTRAINT fk_cb_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id);

-- 4.3 categorias_financeiras
ALTER TABLE categorias_financeiras
    RENAME COLUMN created_at TO criado_em,
    RENAME COLUMN updated_at TO atualizado_em,
    ADD COLUMN criado_por_id     VARCHAR(36) NULL,
    ADD COLUMN ip_criacao        VARCHAR(64) NULL,
    ADD COLUMN atualizado_por_id VARCHAR(36) NULL,
    ADD COLUMN ip_atualizacao    VARCHAR(64) NULL,
    ADD COLUMN excluido_em       DATETIME(6) NULL,
    ADD COLUMN excluido_por_id   VARCHAR(36) NULL,
    ADD COLUMN ip_exclusao       VARCHAR(64) NULL,
    ADD CONSTRAINT fk_cat_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    ADD CONSTRAINT fk_cat_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    ADD CONSTRAINT fk_cat_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id);

-- 4.4 centros_custo
ALTER TABLE centros_custo
    RENAME COLUMN created_at TO criado_em,
    RENAME COLUMN updated_at TO atualizado_em,
    ADD COLUMN criado_por_id     VARCHAR(36) NULL,
    ADD COLUMN ip_criacao        VARCHAR(64) NULL,
    ADD COLUMN atualizado_por_id VARCHAR(36) NULL,
    ADD COLUMN ip_atualizacao    VARCHAR(64) NULL,
    ADD COLUMN excluido_em       DATETIME(6) NULL,
    ADD COLUMN excluido_por_id   VARCHAR(36) NULL,
    ADD COLUMN ip_exclusao       VARCHAR(64) NULL,
    ADD CONSTRAINT fk_cc_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    ADD CONSTRAINT fk_cc_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    ADD CONSTRAINT fk_cc_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id);

-- 4.5 contas_a_pagar
ALTER TABLE contas_a_pagar
    RENAME COLUMN created_at TO criado_em,
    RENAME COLUMN updated_at TO atualizado_em,
    RENAME COLUMN deleted_at TO excluido_em,
    ADD COLUMN criado_por_id     VARCHAR(36) NULL,
    ADD COLUMN ip_criacao        VARCHAR(64) NULL,
    ADD COLUMN atualizado_por_id VARCHAR(36) NULL,
    ADD COLUMN ip_atualizacao    VARCHAR(64) NULL,
    ADD COLUMN excluido_por_id   VARCHAR(36) NULL,
    ADD COLUMN ip_exclusao       VARCHAR(64) NULL,
    ADD CONSTRAINT fk_cp_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    ADD CONSTRAINT fk_cp_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    ADD CONSTRAINT fk_cp_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id);

-- 4.6 contas_a_receber
ALTER TABLE contas_a_receber
    RENAME COLUMN created_at TO criado_em,
    RENAME COLUMN updated_at TO atualizado_em,
    RENAME COLUMN deleted_at TO excluido_em,
    ADD COLUMN criado_por_id     VARCHAR(36) NULL,
    ADD COLUMN ip_criacao        VARCHAR(64) NULL,
    ADD COLUMN atualizado_por_id VARCHAR(36) NULL,
    ADD COLUMN ip_atualizacao    VARCHAR(64) NULL,
    ADD COLUMN excluido_por_id   VARCHAR(36) NULL,
    ADD COLUMN ip_exclusao       VARCHAR(64) NULL,
    ADD CONSTRAINT fk_cr_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    ADD CONSTRAINT fk_cr_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    ADD CONSTRAINT fk_cr_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id);

-- 4.7 movimentacoes_financeiras
ALTER TABLE movimentacoes_financeiras
    RENAME COLUMN created_at TO criado_em,
    RENAME COLUMN updated_at TO atualizado_em,
    ADD COLUMN criado_por_id     VARCHAR(36) NULL,
    ADD COLUMN ip_criacao        VARCHAR(64) NULL,
    ADD COLUMN atualizado_por_id VARCHAR(36) NULL,
    ADD COLUMN ip_atualizacao    VARCHAR(64) NULL,
    ADD COLUMN excluido_em       DATETIME(6) NULL,
    ADD COLUMN excluido_por_id   VARCHAR(36) NULL,
    ADD COLUMN ip_exclusao       VARCHAR(64) NULL,
    ADD CONSTRAINT fk_mov_criado_por     FOREIGN KEY (criado_por_id)     REFERENCES usuarios(id),
    ADD CONSTRAINT fk_mov_atualizado_por FOREIGN KEY (atualizado_por_id) REFERENCES usuarios(id),
    ADD CONSTRAINT fk_mov_excluido_por   FOREIGN KEY (excluido_por_id)   REFERENCES usuarios(id);
