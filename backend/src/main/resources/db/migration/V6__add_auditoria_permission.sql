-- =============================================================================
-- V6: Permissao de Auditoria (LGPD) + Concessao automatica aos Socios Admin
-- =============================================================================

INSERT INTO permissoes (id, codigo, modulo, recurso, acao, descricao) VALUES
    ('10000000-0000-0000-0000-000000000007', 'AUDITORIA:LER', 'IAM', 'AUDITORIA', 'LER', 'Visualizar trilha de auditoria (LGPD) do escritorio');

-- Garante que escritorios ja cadastrados recebam a nova permissao no grupo Socio Administrador
INSERT IGNORE INTO grupo_permissoes (grupo_id, permissao_id)
SELECT g.id, '10000000-0000-0000-0000-000000000007'
FROM grupos g
WHERE g.sistema_padrao = TRUE
  AND g.nome = 'Socio Administrador';
