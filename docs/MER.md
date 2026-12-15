# MER v2 (Definitivo) — Modelo Entidade-Relacionamento (`Projeto Advogado`)

Documentacao oficial da arquitetura de dados **SaaS Multi-Tenant** em **MySQL 8.4 (`utf8mb4`)**, **100% em Portugues**, com **32 tabelas** organizadas em 4 dominios.

---

## Padrao Obrigatorio de Chaves, Autoria e IP (Todas as Tabelas)

Todas as chaves primarias usam **`UUID`** (`VARCHAR(36)`). Para evitar repeticao, as entidades Java herdam uma das duas superclasses (`@MappedSuperclass`):

### 1. `EntidadeBaseImutavel` *(logs, historicos e registros que nao sao editados)*
| Coluna MySQL | Tipo | Descricao |
| :--- | :--- | :--- |
| `id` | `VARCHAR(36) PK` | UUID unico do registro |
| `escritorio_id` | `VARCHAR(36) FK` | Tenant (escritorio dono do dado — `@TenantId`) |
| `criado_em` | `DATETIME(6)` | Data/hora UTC da criacao |
| `criado_por_id` | `VARCHAR(36) FK -> usuarios(id)` | Usuario que criou o registro |
| `ip_criacao` | `VARCHAR(64)` | Endereco IP de origem da criacao |

### 2. `EntidadeBaseTenant` *(estende `EntidadeBaseImutavel` — para todas as entidades editaveis)*
Adiciona as colunas de alteracao e exclusao logica (**Soft Delete**):
| Coluna MySQL | Tipo | Descricao |
| :--- | :--- | :--- |
| `atualizado_em` | `DATETIME(6)` | Data/hora UTC da ultima alteracao |
| `atualizado_por_id` | `VARCHAR(36) FK -> usuarios(id)` | Usuario que alterou por ultimo |
| `ip_atualizacao` | `VARCHAR(64)` | Endereco IP da ultima alteracao |
| `excluido_em` | `DATETIME(6) NULL` | Data/hora do soft delete (`NULL` = ativo) |
| `excluido_por_id` | `VARCHAR(36) FK -> usuarios(id)` | Usuario que apagou o registro |
| `ip_exclusao` | `VARCHAR(64) NULL` | Endereco IP de quem apagou |

> **Por que manter autoria/IP em cada tabela E tambem `logs_auditoria`?**
> - As colunas em cada tabela respondem instantaneamente em qualquer consulta: *"quem criou, alterou ou apagou este registro e de qual IP?"*.
> - A tabela `logs_auditoria` guarda a **linha do tempo historica** de todas as alteracoes anteriores (`dados_antes` / `dados_depois` em JSON) para conformidade com a **LGPD**.

---

## 1. Dominio IAM — Escritorios, Usuarios, Grupos, Permissoes, Sessoes e Auditoria (9 tabelas)

```mermaid
erDiagram
    ESCRITORIOS ||--o{ USUARIOS : "possui"
    ESCRITORIOS ||--o{ GRUPOS : "define"
    ESCRITORIOS ||--o{ LOGS_AUDITORIA : "registra"

    USUARIOS ||--o{ USUARIO_GRUPOS : "pertence"
    GRUPOS ||--o{ USUARIO_GRUPOS : "agrupa"
    GRUPOS ||--o{ GRUPO_PERMISSOES : "concede"
    PERMISSOES ||--o{ GRUPO_PERMISSOES : "compoe"
    USUARIOS ||--o{ USUARIO_PERMISSOES_EXCECAO : "excecao"
    PERMISSOES ||--o{ USUARIO_PERMISSOES_EXCECAO : "refere"
    USUARIOS ||--o{ TOKENS_ATUALIZACAO : "mantem_sessao"
    USUARIOS ||--o{ LOGS_AUDITORIA : "executa"

    ESCRITORIOS {
        varchar id PK "UUID"
        varchar razao_social
        varchar nome_fantasia
        varchar cnpj UK
        varchar oab_sociedade
        varchar plano "INICIAL|PROFISSIONAL|EMPRESARIAL"
        varchar status "ATIVO|SUSPENSO|INATIVO"
        datetime criado_em
        varchar criado_por_id FK
        varchar ip_criacao
        datetime atualizado_em
        varchar atualizado_por_id FK
        varchar ip_atualizacao
        datetime excluido_em
        varchar excluido_por_id FK
        varchar ip_exclusao
    }

    PERMISSOES {
        varchar id PK "UUID - catalogo global"
        varchar codigo UK
        varchar modulo
        varchar recurso
        varchar acao
        varchar descricao
    }

    GRUPOS {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar nome
        varchar descricao
        boolean sistema_padrao
        boolean ativo
        datetime criado_em
        varchar criado_por_id FK
        varchar ip_criacao
        datetime atualizado_em
        varchar atualizado_por_id FK
        varchar ip_atualizacao
        datetime excluido_em
        varchar excluido_por_id FK
        varchar ip_exclusao
    }

    USUARIOS {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar funcionario_id FK
        varchar nome
        varchar email
        varchar senha_hash
        boolean ativo
        boolean mfa_ativo
        datetime ultimo_acesso
        datetime criado_em
        varchar criado_por_id FK
        varchar ip_criacao
        datetime atualizado_em
        varchar atualizado_por_id FK
        varchar ip_atualizacao
        datetime excluido_em
        varchar excluido_por_id FK
        varchar ip_exclusao
    }

    USUARIO_GRUPOS {
        varchar usuario_id PK,FK
        varchar grupo_id PK,FK
        datetime atribuido_em
        varchar atribuido_por_id FK
        varchar ip_atribuicao
    }

    GRUPO_PERMISSOES {
        varchar grupo_id PK,FK
        varchar permissao_id PK,FK
        datetime atribuido_em
        varchar atribuido_por_id FK
        varchar ip_atribuicao
    }

    USUARIO_PERMISSOES_EXCECAO {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar usuario_id FK
        varchar permissao_id FK
        varchar efeito "PERMITIR|NEGAR"
        datetime criado_em
        varchar criado_por_id FK
        varchar ip_criacao
    }

    TOKENS_ATUALIZACAO {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar usuario_id FK
        varchar token_hash UK
        varchar dispositivo
        datetime expira_em
        boolean revogado
        datetime criado_em
        varchar ip_criacao
    }

    LOGS_AUDITORIA {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar usuario_id FK
        varchar entidade
        varchar entidade_id
        varchar acao
        json dados_antes
        json dados_depois
        varchar ip_criacao
        datetime criado_em
    }
```

---

## 2. Dominio RH — Funcionarios, Vinculos, Reajustes e Ocorrencias (7 tabelas)

```mermaid
erDiagram
    TIPOS_VINCULO ||--o{ FUNCIONARIOS : "classifica"
    DEPARTAMENTOS ||--o{ FUNCIONARIOS : "aloca"
    CARGOS ||--o{ FUNCIONARIOS : "ocupa"
    FUNCIONARIOS ||--o| USUARIOS : "pode_ter_login"
    FUNCIONARIOS ||--o{ FUNCIONARIO_DOCUMENTOS : "possui"
    FUNCIONARIOS ||--o{ FUNCIONARIO_HISTORICO_REMUNERACAO : "registra"
    FUNCIONARIOS ||--o{ FUNCIONARIO_OCORRENCIAS_RH : "tem"

    TIPOS_VINCULO {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar codigo "CLT|TERCEIRO_PJ|SOCIO|ESTAGIARIO"
        varchar nome
        boolean gera_folha_clt
        boolean exige_nf
        boolean ativo
        varchar criado_por_id FK
        varchar ip_criacao
        varchar atualizado_por_id FK
        varchar ip_atualizacao
        varchar excluido_por_id FK
        varchar ip_exclusao
    }

    DEPARTAMENTOS {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar nome
        varchar descricao
        boolean ativo
        varchar criado_por_id FK
        varchar ip_criacao
        varchar atualizado_por_id FK
        varchar ip_atualizacao
        varchar excluido_por_id FK
        varchar ip_exclusao
    }

    CARGOS {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar nome
        varchar nivel
        varchar descricao
        boolean ativo
        varchar criado_por_id FK
        varchar ip_criacao
        varchar atualizado_por_id FK
        varchar ip_atualizacao
        varchar excluido_por_id FK
        varchar ip_exclusao
    }

    FUNCIONARIOS {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar tipo_vinculo_id FK
        varchar departamento_id FK
        varchar cargo_id FK
        varchar nome_completo
        varchar cpf_cnpj
        varchar rg
        date data_nascimento
        varchar oab_numero
        varchar oab_uf
        varchar email_pessoal
        varchar telefone
        date data_admissao
        date data_demissao
        varchar status "ATIVO|FERIAS|AFASTADO|DESLIGADO"
        decimal remuneracao_base
        int dia_pagamento
        json dados_bancarios
        varchar criado_por_id FK
        varchar ip_criacao
        varchar atualizado_por_id FK
        varchar ip_atualizacao
        varchar excluido_por_id FK
        varchar ip_exclusao
    }

    FUNCIONARIO_HISTORICO_REMUNERACAO {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar funcionario_id FK
        varchar cargo_id FK
        decimal valor_anterior
        decimal valor_novo
        date data_vigencia
        varchar motivo
        datetime criado_em
        varchar criado_por_id FK
        varchar ip_criacao
    }

    FUNCIONARIO_OCORRENCIAS_RH {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar funcionario_id FK
        varchar tipo "FERIAS|ATESTADO|AFASTAMENTO|BONUS|ADVERTENCIA"
        date data_inicio
        date data_fim
        decimal valor_impacto
        varchar status "REGISTRADA|APROVADA|CONCLUIDA|CANCELADA"
        varchar criado_por_id FK
        varchar ip_criacao
        varchar atualizado_por_id FK
        varchar ip_atualizacao
        varchar excluido_por_id FK
        varchar ip_exclusao
    }

    FUNCIONARIO_DOCUMENTOS {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar funcionario_id FK
        varchar tipo_documento
        varchar chave_arquivo
        date data_validade
        datetime criado_em
        varchar criado_por_id FK
        varchar ip_criacao
        datetime excluido_em
        varchar excluido_por_id FK
        varchar ip_exclusao
    }
```

---

## 3. Dominio Juridico — Clientes, Contratos e Processos (9 tabelas)

```mermaid
erDiagram
    FUNCIONARIOS ||--o{ CLIENTES : "responsavel"
    CLIENTES ||--o{ CONTRATOS : "firma"
    FORNECEDORES ||--o{ CONTRATOS : "fornece"
    FUNCIONARIOS ||--o{ CONTRATOS : "terceiro_pj"
    CONTRATOS ||--o{ CONTRATO_PARCELAS : "divide_em"

    CLIENTES ||--o{ PROCESSOS : "e_cliente_de"
    CONTRATOS ||--o{ PROCESSOS : "vincula"
    FUNCIONARIOS ||--o{ PROCESSOS : "advogado_resp"
    PROCESSOS ||--o{ PROCESSO_PARTES : "envolve"
    PROCESSOS ||--o{ PROCESSO_RESPONSAVEIS : "equipe"
    FUNCIONARIOS ||--o{ PROCESSO_RESPONSAVEIS : "atua_em"
    PROCESSOS ||--o{ PROCESSO_ANDAMENTOS : "registra"
    PROCESSOS ||--o{ PROCESSO_PRAZOS : "agenda"
    FUNCIONARIOS ||--o{ PROCESSO_PRAZOS : "cumpre"
    PROCESSOS ||--o{ PROCESSO_DOCUMENTOS : "anexa"

    CLIENTES {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar tipo_pessoa "PF|PJ"
        varchar nome_razao_social
        varchar nome_fantasia
        varchar cpf_cnpj
        varchar email
        varchar telefone
        json endereco
        varchar responsavel_id FK
        varchar status "PROSPECTO|ATIVO|INATIVO"
        varchar criado_por_id FK
        varchar ip_criacao
        varchar atualizado_por_id FK
        varchar ip_atualizacao
        varchar excluido_por_id FK
        varchar ip_exclusao
    }

    CONTRATOS {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar numero_contrato
        varchar tipo_contrato
        varchar cliente_id FK
        varchar fornecedor_id FK
        varchar funcionario_id FK
        varchar titulo
        varchar modalidade_cobranca
        decimal valor_total
        decimal percentual_exito
        date data_inicio
        date data_fim
        boolean renovacao_automatica
        varchar status
        varchar chave_documento
        varchar criado_por_id FK
        varchar ip_criacao
        varchar atualizado_por_id FK
        varchar ip_atualizacao
        varchar excluido_por_id FK
        varchar ip_exclusao
    }

    CONTRATO_PARCELAS {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar contrato_id FK
        int numero_parcela
        date data_vencimento
        decimal valor
        varchar status "PREVISTA|FATURADA|PAGA|CANCELADA"
        varchar criado_por_id FK
        varchar ip_criacao
        varchar atualizado_por_id FK
        varchar ip_atualizacao
        varchar excluido_por_id FK
        varchar ip_exclusao
    }

    PROCESSOS {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar numero_cnj
        varchar titulo
        varchar cliente_id FK
        varchar contrato_id FK
        varchar advogado_responsavel_id FK
        varchar area_direito
        varchar tribunal
        varchar vara_orgao
        varchar comarca
        varchar uf
        varchar fase_atual
        varchar status
        decimal valor_causa
        varchar risco_perda
        date data_distribuicao
        boolean segredo_justica
        varchar criado_por_id FK
        varchar ip_criacao
        varchar atualizado_por_id FK
        varchar ip_atualizacao
        varchar excluido_por_id FK
        varchar ip_exclusao
    }

    PROCESSO_PARTES {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar processo_id FK
        varchar cliente_id FK
        varchar nome
        varchar cpf_cnpj
        varchar papel
        boolean principal
        varchar criado_por_id FK
        varchar ip_criacao
        varchar atualizado_por_id FK
        varchar ip_atualizacao
        varchar excluido_por_id FK
        varchar ip_exclusao
    }

    PROCESSO_RESPONSAVEIS {
        varchar processo_id PK,FK
        varchar funcionario_id PK,FK
        varchar papel "RESPONSAVEL|CO_RESPONSAVEL|ESTAGIARIO"
        datetime atribuido_em
        varchar atribuido_por_id FK
        varchar ip_atribuicao
    }

    PROCESSO_ANDAMENTOS {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar processo_id FK
        datetime data_andamento
        varchar titulo
        text descricao
        varchar origem "MANUAL|SINCRONIZACAO_TRIBUNAL"
        datetime criado_em
        varchar criado_por_id FK
        varchar ip_criacao
    }

    PROCESSO_PRAZOS {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar processo_id FK
        varchar responsavel_id FK
        varchar tipo
        varchar titulo
        datetime data_inicio
        datetime data_limite
        varchar prioridade
        varchar status
        varchar criado_por_id FK
        varchar ip_criacao
        varchar atualizado_por_id FK
        varchar ip_atualizacao
        varchar excluido_por_id FK
        varchar ip_exclusao
    }

    PROCESSO_DOCUMENTOS {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar processo_id FK
        varchar andamento_id FK
        varchar nome_arquivo
        varchar tipo_peca
        varchar chave_arquivo
        varchar tipo_mime
        bigint tamanho_bytes
        datetime criado_em
        varchar criado_por_id FK
        varchar ip_criacao
        datetime excluido_em
        varchar excluido_por_id FK
        varchar ip_exclusao
    }
```

---

## 4. Dominio Financeiro — Contas a Pagar, Receber e Fluxo de Caixa (7 tabelas)

```mermaid
erDiagram
    FORNECEDORES ||--o{ CONTAS_A_PAGAR : "cobra"
    FUNCIONARIOS ||--o{ CONTAS_A_PAGAR : "folha_ou_pj"
    CONTRATOS ||--o{ CONTAS_A_PAGAR : "origina"
    PROCESSOS ||--o{ CONTAS_A_PAGAR : "custas"
    CATEGORIAS_FINANCEIRAS ||--o{ CONTAS_A_PAGAR : "classifica"
    CENTROS_CUSTO ||--o{ CONTAS_A_PAGAR : "apropria"

    CLIENTES ||--o{ CONTAS_A_RECEBER : "paga"
    CONTRATOS ||--o{ CONTAS_A_RECEBER : "origina"
    PROCESSOS ||--o{ CONTAS_A_RECEBER : "vincula"
    CATEGORIAS_FINANCEIRAS ||--o{ CONTAS_A_RECEBER : "classifica"
    CENTROS_CUSTO ||--o{ CONTAS_A_RECEBER : "apropria"

    CONTAS_BANCARIAS ||--o{ MOVIMENTACOES_FINANCEIRAS : "movimenta"
    CATEGORIAS_FINANCEIRAS ||--o{ MOVIMENTACOES_FINANCEIRAS : "categoriza"
    CONTAS_A_PAGAR ||--o{ MOVIMENTACOES_FINANCEIRAS : "baixa_saida"
    CONTAS_A_RECEBER ||--o{ MOVIMENTACOES_FINANCEIRAS : "baixa_entrada"

    FORNECEDORES {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar razao_social
        varchar nome_fantasia
        varchar cpf_cnpj
        varchar email
        varchar telefone
        json dados_bancarios
        boolean ativo
        varchar criado_por_id FK
        varchar ip_criacao
        varchar atualizado_por_id FK
        varchar ip_atualizacao
        varchar excluido_por_id FK
        varchar ip_exclusao
    }

    CONTAS_BANCARIAS {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar nome
        varchar banco_codigo
        varchar agencia
        varchar numero_conta
        varchar tipo
        decimal saldo_inicial
        decimal saldo_atual
        boolean ativo
        varchar criado_por_id FK
        varchar ip_criacao
        varchar atualizado_por_id FK
        varchar ip_atualizacao
        varchar excluido_por_id FK
        varchar ip_exclusao
    }

    CATEGORIAS_FINANCEIRAS {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar categoria_pai_id FK
        varchar codigo
        varchar nome
        varchar tipo "RECEITA|DESPESA"
        boolean ativo
        varchar criado_por_id FK
        varchar ip_criacao
        varchar atualizado_por_id FK
        varchar ip_atualizacao
        varchar excluido_por_id FK
        varchar ip_exclusao
    }

    CENTROS_CUSTO {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar codigo
        varchar nome
        boolean ativo
        varchar criado_por_id FK
        varchar ip_criacao
        varchar atualizado_por_id FK
        varchar ip_atualizacao
        varchar excluido_por_id FK
        varchar ip_exclusao
    }

    CONTAS_A_PAGAR {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar fornecedor_id FK
        varchar funcionario_id FK
        varchar contrato_id FK
        varchar processo_id FK
        varchar categoria_id FK
        varchar centro_custo_id FK
        varchar descricao
        decimal valor_original
        decimal juros_multa
        decimal desconto
        decimal valor_pago
        date data_competencia
        date data_vencimento
        date data_pagamento
        varchar status
        varchar criado_por_id FK
        varchar ip_criacao
        varchar atualizado_por_id FK
        varchar ip_atualizacao
        varchar excluido_por_id FK
        varchar ip_exclusao
    }

    CONTAS_A_RECEBER {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar cliente_id FK
        varchar contrato_id FK
        varchar processo_id FK
        varchar categoria_id FK
        varchar centro_custo_id FK
        varchar descricao
        decimal valor_original
        decimal valor_recebido
        date data_competencia
        date data_vencimento
        date data_recebimento
        varchar status
        varchar criado_por_id FK
        varchar ip_criacao
        varchar atualizado_por_id FK
        varchar ip_atualizacao
        varchar excluido_por_id FK
        varchar ip_exclusao
    }

    MOVIMENTACOES_FINANCEIRAS {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar conta_bancaria_id FK
        varchar categoria_id FK
        varchar centro_custo_id FK
        varchar conta_pagar_id FK
        varchar conta_receber_id FK
        varchar tipo "ENTRADA|SAIDA|TRANSFERENCIA"
        date data_movimentacao
        date data_competencia
        decimal valor
        varchar descricao
        boolean conciliado
        datetime criado_em
        varchar criado_por_id FK
        varchar ip_criacao
    }
```

---

## Mapa de Evolucao (De `V1..V6` para o MER v2)

| O que muda na Etapa 7 (`Issue #11`) | De (atual) | Para (MER v2 — 100% PT-BR) |
| :--- | :--- | :--- |
| Tabela de logs | `audit_logs` | `logs_auditoria` |
| Tabela de excecoes de permissao | `usuario_permissoes_override` | `usuario_permissoes_excecao` (`PERMITIR`/`NEGAR`) |
| Colunas de datas em todas as tabelas | `created_at`, `updated_at`, `deleted_at` | `criado_em`, `atualizado_em`, `excluido_em` |
| Autoria em todas as tabelas | *(inexistente)* | `criado_por_id`, `atualizado_por_id`, `excluido_por_id` |
| IP em todas as tabelas | *(so em `audit_logs`)* | `ip_criacao`, `ip_atualizacao`, `ip_exclusao` |
| Chaves de arquivo | `storage_key`, `documento_storage_key` | `chave_arquivo`, `chave_documento` |
| Novas tabelas/colunas (`Issue #12`) | *(inexistentes)* | `contratos.fornecedor_id`, `processo_documentos`, `processo_responsaveis`, `tokens_atualizacao` |
