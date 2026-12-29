# Modelo de dados

Cada serviço tem seu próprio banco. Os scripts estão em `scripts\schema-planos.sql` e `scripts\schema-matriculas.sql`.

## db_planos (planos-service)

```mermaid
erDiagram
    INSTRUTORES ||--o{ MODALIDADES : "ministra"
    MODALIDADES ||--o{ PLANO_MODALIDADES : "faz parte de"
    PLANOS ||--|{ PLANO_MODALIDADES : "inclui"
    MODALIDADES ||--o{ RESERVAS_VAGA : "tem vagas ocupadas"

    INSTRUTORES {
        bigint id PK
        varchar nome
        varchar cref UK
        varchar especialidade
        boolean ativo
    }
    MODALIDADES {
        bigint id PK
        varchar nome UK
        varchar descricao
        bigint instrutor_id FK
        int vagas_total
        boolean ativa
    }
    PLANOS {
        bigint id PK
        varchar nome UK
        varchar descricao
        decimal valor_mensal
        int duracao_meses
        int limite_checkins_semana
        boolean ativo
    }
    PLANO_MODALIDADES {
        bigint plano_id PK, FK
        bigint modalidade_id PK, FK
    }
    RESERVAS_VAGA {
        varchar codigo PK
        bigint modalidade_id FK
        datetime criada_em
    }
```

O número de vagas ocupadas não é uma coluna: é a contagem de linhas em `reservas_vaga`. Assim não existe contador que possa ficar errado.

## db_matriculas (matriculas-service)

```mermaid
erDiagram
    ALUNOS ||--o{ MATRICULAS : "contrata"
    MATRICULAS ||--|{ MENSALIDADES : "gera"
    MATRICULAS ||--o{ CHECKINS : "registra"

    ALUNOS {
        bigint id PK
        varchar nome
        varchar cpf UK
        varchar email UK
        varchar telefone
        date data_nascimento
    }
    MATRICULAS {
        bigint id PK
        bigint aluno_id FK
        bigint plano_id "referência externa"
        varchar plano_nome "cópia"
        bigint modalidade_id "referência externa"
        varchar modalidade_nome "cópia"
        decimal valor_mensal "cópia"
        int limite_checkins_semana "cópia"
        varchar objetivo
        int dia_vencimento
        date data_inicio
        date data_fim
        varchar status "ATIVA, CANCELADA ou ENCERRADA"
        varchar codigo_reserva UK
    }
    MENSALIDADES {
        bigint id PK
        bigint matricula_id FK
        int numero
        decimal valor
        date vencimento
        varchar status "PENDENTE, PAGA ou CANCELADA"
        date data_pagamento
    }
    CHECKINS {
        bigint id PK
        bigint matricula_id FK
        datetime data_hora
    }
    LIBERACOES_PENDENTES {
        varchar codigo_reserva PK
        datetime criada_em
    }
```

- `plano_id`, `modalidade_id` e `codigo_reserva` apontam para registros do outro serviço. Não há chave estrangeira entre bancos.
- `liberacoes_pendentes` guarda as vagas que o `planos-service` ainda precisa liberar. A linha é apagada quando ele confirma.
