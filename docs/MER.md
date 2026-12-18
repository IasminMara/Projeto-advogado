# MER v2 (Definitivo) — Modelo Entidade-Relacionamento (`Projeto Advogado`)

Documentacao oficial da arquitetura de dados **Multi-Escritorio (SaaS)** em **MySQL 8.4**, **100% em Portugues**, com **36 tabelas** organizadas em 4 dominios.

---

## Padrao Unico Obrigatorio em TODAS as 35 Tabelas

1. **Chave Primaria (`PK`)**: TODAS as 35 tabelas possuem `id` em formato **`UUID`** (`VARCHAR(36)`).
2. **100% em Portugues**: todos os nomes de tabelas, colunas, valores de dominio e superclasses Java estao em portugues. *(Apenas os tipos fisicos do SQL — `varchar`, `datetime`, `decimal`, `boolean`, `int`, `date`, `text`, `json` — seguem a sintaxe obrigatoria do MySQL.)*
3. **Autoria Completa (Quem CRIOU, ALTEROU e APAGOU) + IP em TODAS as 35 tabelas**:

### Hierarquia de Heranca Java (`@MappedSuperclass`)
- **`EntidadeBaseAuditoria`** *(usada por tabelas globais: `escritorios` e `permissoes`)*: possui `id` (UUID) + os **9 campos obrigatorios de autoria e IP** abaixo.
- **`EntidadeBaseEscritorio`** *(estende `EntidadeBaseAuditoria` — usada pelas outras **33 tabelas** de negocio)*: adiciona `escritorio_id` (`VARCHAR(36) FK`) para isolamento entre escritorios (`@TenantId`).

| Momento | Coluna MySQL | Tipo | Descricao |
| :--- | :--- | :--- | :--- |
| **CRIACAO** | `criado_em` | `DATETIME(6)` | Data e hora (UTC) da criacao |
| **CRIACAO** | `criado_por_id` | `VARCHAR(36) FK -> usuarios(id)` | UUID do usuario que **CRIOU** o registro |
| **CRIACAO** | `ip_criacao` | `VARCHAR(64)` | Endereco IP de quem **CRIOU** |
| **ALTERACAO** | `atualizado_em` | `DATETIME(6)` | Data e hora (UTC) da ultima alteracao |
| **ALTERACAO** | `atualizado_por_id` | `VARCHAR(36) FK -> usuarios(id)` | UUID do usuario que **ALTEROU** por ultimo |
| **ALTERACAO** | `ip_atualizacao` | `VARCHAR(64)` | Endereco IP de quem **ALTEROU** |
| **EXCLUSAO** | `excluido_em` | `DATETIME(6) NULL` | Data e hora da exclusao logica (`NULL` = ativo) |
| **EXCLUSAO** | `excluido_por_id` | `VARCHAR(36) FK -> usuarios(id)` | UUID do usuario que **APAGOU** o registro |
| **EXCLUSAO** | `ip_exclusao` | `VARCHAR(64) NULL` | Endereco IP de quem **APAGOU** |

> **Observacao de boa pratica (LGPD e Integridade):**
> - Nas tabelas de historico/auditoria (`registros_auditoria`, `movimentacoes_financeiras`, `processo_andamentos`, `funcionario_historico_remuneracao`), as colunas de alteracao e exclusao existem para manter o padrao unico do banco, mas a regra de negocio Java **impede alterar ou apagar** esses registros (mantendo `atualizado_por_id` e `excluido_por_id` nulos).
> - No cadastro inicial de um novo escritorio (quando ainda nao existe usuario logado), `criado_por_id` inicia nulo e passa a ser preenchido em todas as acoes autenticadas seguintes.

---

## 1. Dominio Acesso, Seguranca, Auditoria e Notificacoes (10 tabelas)

```mermaid
erDiagram
    ESCRITORIOS ||--o{ USUARIOS : "possui"
    ESCRITORIOS ||--o{ GRUPOS : "define"
    ESCRITORIOS ||--o{ REGISTROS_AUDITORIA : "registra"
    ESCRITORIOS ||--o{ NOTIFICACOES : "envia"

    USUARIOS ||--o{ USUARIO_GRUPOS : "pertence"
    GRUPOS ||--o{ USUARIO_GRUPOS : "agrupa"
    GRUPOS ||--o{ GRUPO_PERMISSOES : "concede"
    PERMISSOES ||--o{ GRUPO_PERMISSOES : "compoe"
    USUARIOS ||--o{ USUARIO_PERMISSOES_EXCECAO : "excecao"
    PERMISSOES ||--o{ USUARIO_PERMISSOES_EXCECAO : "refere"
    USUARIOS ||--o{ SESSOES_ACESSO : "mantem_sessao"
    USUARIOS ||--o{ TOKENS_RECUPERACAO_SENHA : "recupera_senha"
    USUARIOS ||--o{ REGISTROS_AUDITORIA : "executa"
    USUARIOS ||--o{ NOTIFICACOES : "recebe"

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
        varchar id PK "UUID"
        varchar codigo UK
        varchar modulo
        varchar recurso
        varchar acao
        varchar descricao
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
        varchar cliente_id FK "Portal do Cliente"
        varchar nome
        varchar email
        varchar senha_criptografada
        boolean ativo
        boolean autenticacao_dois_fatores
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
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar usuario_id FK
        varchar grupo_id FK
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

    GRUPO_PERMISSOES {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar grupo_id FK
        varchar permissao_id FK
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

    USUARIO_PERMISSOES_EXCECAO {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar usuario_id FK
        varchar permissao_id FK
        varchar efeito "PERMITIR|NEGAR"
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

    SESSOES_ACESSO {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar usuario_id FK
        varchar codigo_renovacao_criptografado UK
        varchar dispositivo
        datetime expira_em
        boolean revogada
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

    REGISTROS_AUDITORIA {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar usuario_id FK
        varchar entidade
        varchar entidade_id
        varchar acao
        json dados_antes
        json dados_depois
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

    NOTIFICACOES {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar usuario_id FK
        varchar tipo "PRAZO|FINANCEIRO|TAREFA|SISTEMA"
        varchar titulo
        text mensagem
        varchar entidade_referencia
        varchar entidade_id
        boolean lida
        datetime lida_em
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
```

---

## 2. Dominio Recursos Humanos (RH) — Funcionarios, Vinculos, Reajustes e Ocorrencias (7 tabelas)

```mermaid
erDiagram
    TIPOS_VINCULO ||--o{ FUNCIONARIOS : "classifica"
    DEPARTAMENTOS ||--o{ FUNCIONARIOS : "aloca"
    CARGOS ||--o{ FUNCIONARIOS : "ocupa"
    FUNCIONARIOS ||--o| USUARIOS : "pode_ter_acesso"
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

    DEPARTAMENTOS {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar nome
        varchar descricao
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

    CARGOS {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar nome
        varchar nivel
        varchar descricao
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
        datetime atualizado_em
        varchar atualizado_por_id FK
        varchar ip_atualizacao
        datetime excluido_em
        varchar excluido_por_id FK
        varchar ip_exclusao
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
        datetime atualizado_em
        varchar atualizado_por_id FK
        varchar ip_atualizacao
        datetime excluido_em
        varchar excluido_por_id FK
        varchar ip_exclusao
    }
```

---

## 3. Dominio Juridico — Clientes, Contatos, Contratos, Processos e Tarefas (11 tabelas)

```mermaid
erDiagram
    FUNCIONARIOS ||--o{ CLIENTES : "responsavel"
    CLIENTES ||--o{ CLIENTE_CONTATOS : "possui_contatos"
    CLIENTES ||--o{ CONTRATOS : "firma"
    FORNECEDORES ||--o{ CONTRATOS : "fornece"
    FUNCIONARIOS ||--o{ CONTRATOS : "terceiro_pj"
    CONTRATOS ||--o{ CONTRATO_PARCELAS : "divide_em"

    CLIENTES ||--o{ PROCESSOS : "e_cliente_de"
    CONTRATOS ||--o{ PROCESSOS : "vincula"
    FUNCIONARIOS ||--o{ PROCESSOS : "advogado_responsavel"
    PROCESSOS ||--o{ PROCESSO_PARTES : "envolve"
    PROCESSOS ||--o{ PROCESSO_RESPONSAVEIS : "equipe"
    FUNCIONARIOS ||--o{ PROCESSO_RESPONSAVEIS : "atua_em"
    PROCESSOS ||--o{ PROCESSO_ANDAMENTOS : "registra"
    PROCESSOS ||--o{ PROCESSO_PRAZOS : "agenda"
    FUNCIONARIOS ||--o{ PROCESSO_PRAZOS : "cumpre"
    PROCESSOS ||--o{ PROCESSO_DOCUMENTOS : "anexa"

    CLIENTES ||--o{ TAREFAS : "origina_opcional"
    PROCESSOS ||--o{ TAREFAS : "vincula_opcional"
    FUNCIONARIOS ||--o{ TAREFAS : "executa"

    CLIENTES {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar tipo_pessoa "PF|PJ"
        varchar nome_razao_social
        varchar nome_fantasia
        varchar cpf_cnpj
        varchar rg_ie
        varchar email
        varchar telefone
        json endereco
        text observacoes
        varchar responsavel_id FK
        varchar status "PROSPECTO|ATIVO|INATIVO"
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

    CLIENTE_CONTATOS {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar cliente_id FK
        varchar nome
        varchar cargo_funcao "SOCIO|FINANCEIRO|JURIDICO|OUTRO"
        varchar email
        varchar telefone
        varchar whatsapp
        boolean principal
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

    CONTRATO_PARCELAS {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar contrato_id FK
        int numero_parcela
        date data_vencimento
        decimal valor
        varchar status "PREVISTA|FATURADA|PAGA|CANCELADA"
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

    PROCESSO_PARTES {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar processo_id FK
        varchar cliente_id FK
        varchar nome
        varchar cpf_cnpj
        varchar papel
        varchar advogado_nome
        varchar advogado_oab
        boolean principal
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

    PROCESSO_RESPONSAVEIS {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar processo_id FK
        varchar funcionario_id FK
        varchar papel "RESPONSAVEL|CO_RESPONSAVEL|ESTAGIARIO"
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
        datetime atualizado_em
        varchar atualizado_por_id FK
        varchar ip_atualizacao
        datetime excluido_em
        varchar excluido_por_id FK
        varchar ip_exclusao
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

    PROCESSO_DOCUMENTOS {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar processo_id FK
        varchar andamento_id FK
        varchar nome_arquivo
        varchar tipo_peca
        varchar chave_arquivo
        varchar tipo_conteudo
        bigint tamanho_em_bytes
        boolean visivel_cliente "default true"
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

    TAREFAS {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar cliente_id FK "opcional"
        varchar processo_id FK "opcional"
        varchar responsavel_id FK
        varchar titulo
        text descricao
        datetime data_prevista
        datetime concluida_em
        varchar prioridade "BAIXA|MEDIA|ALTA|URGENTE"
        varchar status "PENDENTE|EM_ANDAMENTO|CONCLUIDA|CANCELADA"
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

    CATEGORIAS_FINANCEIRAS {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar categoria_pai_id FK
        varchar codigo
        varchar nome
        varchar tipo "RECEITA|DESPESA"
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

    CENTROS_CUSTO {
        varchar id PK "UUID"
        varchar escritorio_id FK
        varchar codigo
        varchar nome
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
        varchar forma_pagamento "PIX|BOLETO|TRANSFERENCIA|CARTAO|DINHEIRO"
        varchar chave_comprovante
        varchar status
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
        varchar forma_pagamento "PIX|BOLETO|TRANSFERENCIA|CARTAO|DINHEIRO"
        varchar chave_comprovante
        varchar status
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
        datetime atualizado_em
        varchar atualizado_por_id FK
        varchar ip_atualizacao
        datetime excluido_em
        varchar excluido_por_id FK
        varchar ip_exclusao
    }
```

---

## 5. Visao do Portal do Cliente vs Visao da Equipe do Escritorio (`V9` — Anti-IDOR)

> **Principio arquitetural (Fonte Unica de Verdade):** O Portal do Cliente **nao duplica tabelas** — ele usa as mesmas 35 tabelas do banco, isolando o acesso em **2 niveis**:
> 1. **Nivel 1 (`escritorio_id`):** isola Escritorio A de Escritorio B (`@TenantId`).
> 2. **Nivel 2 (`usuarios.cliente_id` + JWT `cliente_id`):** quando `usuarios.cliente_id IS NOT NULL`, o usuario pertence ao grupo **`Cliente Portal`** (`PORTAL_CLIENTE:LER`) e enxerga **somente** os registros ligados ao seu proprio `cliente_id` (e apenas documentos com `visivel_cliente = TRUE`).

```mermaid
erDiagram
    ESCRITORIOS ||--o{ CLIENTES : "atende"
    CLIENTES ||--o| USUARIOS : "acessa_portal (cliente_id)"
    USUARIOS ||--o{ USUARIO_GRUPOS : "possui_perfil"
    GRUPOS ||--o{ USUARIO_GRUPOS : "Cliente Portal"
    CLIENTES ||--o{ PROCESSOS : "acompanha"
    PROCESSOS ||--o{ PROCESSO_ANDAMENTOS : "consulta_historico"
    PROCESSOS ||--o{ PROCESSO_PRAZOS : "consulta_agenda"
    PROCESSOS ||--o{ PROCESSO_DOCUMENTOS : "baixa_se_visivel_cliente"
    CLIENTES ||--o{ CONTRATOS : "consulta_honorarios"
    CONTRATOS ||--o{ CONTRATO_PARCELAS : "acompanha_pagamentos"
```

### Comparativo: O que cada perfil enxerga no mesmo banco

| Area / Tabelas | Equipe do Escritorio (`usuarios.cliente_id IS NULL`) | Portal do Cliente (`usuarios.cliente_id IS NOT NULL`) |
| :--- | :--- | :--- |
| **Rotas da API** | `/api/v1/clientes`, `/processos`, `/contratos`, `/financeiro`, `/rh`, `/tarefas`, `/notificacoes` | **Somente** `/api/v1/portal-cliente/**` e `/api/v1/auth/**` (demais retornam `403`) |
| **Clientes e Contatos** | Todos os clientes do escritorio + liberar/revogar acesso ao Portal | Apenas o proprio perfil (`cliente_id` no JWT) |
| **Processos, Andamentos e Prazos** | Todos os processos do escritorio (incluindo risco de perda e notas internas) | Apenas processos onde `processos.cliente_id = JWT.cliente_id` (sem dados estrategicos internos) |
| **Documentos (`processo_documentos`)** | Todos os arquivos (marca `visivel_cliente = true/false`) | Apenas documentos do proprio processo com **`visivel_cliente = true`** |
| **Contratos e Parcelas** | Contratos de clientes, fornecedores e equipe | Apenas contratos/parcelas onde `contratos.cliente_id = JWT.cliente_id` |
| **Financeiro Interno (`contas_a_pagar`, Fluxo de Caixa) e RH** | Acesso conforme grupo RBAC | **Bloqueado (`403`)** e excluido de alertas internos |

---

## Mapa de Evolucao (Do Banco `V1..V6` ate `V9` — 100% Portugues)

| Etapa / Migration | Situacao Anterior | Como ficou no Banco Atual (`V9`) |
| :--- | :--- | :--- |
| Superclasses Java (`V7 / #11`) | `BaseTenantEntity` / `BaseImmutableTenantEntity` | `EntidadeBaseAuditoria` / `EntidadeBaseEscritorio` |
| Tabela de auditoria (`V7 / #11`) | `audit_logs` | `registros_auditoria` |
| Excecoes de permissao (`V7 / #11`) | `usuario_permissoes_override` (`ALLOW`/`DENY`) | `usuario_permissoes_excecao` (`PERMITIR`/`NEGAR`) |
| Senha e 2FA em `usuarios` (`V7 / #11`) | `senha_hash`, `mfa_ativo` | `senha_criptografada`, `autenticacao_dois_fatores` |
| Colunas de data em todas as tabelas (`V7 / #11`) | `created_at`, `updated_at`, `deleted_at` | `criado_em`, `atualizado_em`, `excluido_em` |
| ID de quem criou, alterou e apagou (`V7 / #11`) | *(inexistente)* | `criado_por_id`, `atualizado_por_id`, `excluido_por_id` em **todas as 35 tabelas** |
| IP de quem criou, alterou e apagou (`V7 / #11`) | *(so em `audit_logs`)* | `ip_criacao`, `ip_atualizacao`, `ip_exclusao` em **todas as 35 tabelas** |
| Chaves de arquivo (`V7 / #11`) | `storage_key`, `documento_storage_key` | `chave_arquivo`, `chave_documento` |
| Plano inicial em `escritorios` (`V7 / #11`) | `STARTER` | `INICIAL` |
| Novas tabelas (`V8 / #12`) | *(inexistentes)* | `sessoes_acesso`, `notificacoes`, `cliente_contatos`, `processo_documentos`, `processo_responsaveis`, `tarefas` |
| Novas colunas (`V8 / #12`) | *(inexistentes)* | `contratos.fornecedor_id`, `clientes.rg_ie`, `clientes.observacoes`, `processo_partes.advogado_nome/oab`, `contas_a_pagar/receber.forma_pagamento` e `chave_comprovante` |
| **Portal do Cliente (`V9 / #23-#25`)** | *(somente usuarios da equipe)* | **`usuarios.cliente_id` (FK -> `clientes`), `processo_documentos.visivel_cliente`, permissao `PORTAL_CLIENTE:LER` e grupo `Cliente Portal`** |
| **Recuperacao de Senha (`V10 / #37`)** | *(inexistente)* | **Nova tabela `tokens_recuperacao_senha` (36a tabela — hash SHA-256, TTL 30 min, 9 colunas auditoria/IP)** |
