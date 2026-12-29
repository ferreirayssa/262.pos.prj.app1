# Arquitetura

## Diagrama

```mermaid
flowchart TB
    Cliente([Navegador / PowerShell / Swagger UI]) -->|HTTP| GW["api-gateway :8080<br/>rotas lb:// + Swagger agregado<br/>gera o X-Correlation-Id"]

    GW -->|"lb://planos-service"| P1["planos-service :8081"]
    GW -->|"lb://planos-service"| P2["planos-service :8091"]
    GW -->|"lb://matriculas-service"| M["matriculas-service :8082<br/>Resilience4j"]

    M -->|"RestClient @LoadBalanced<br/>Retry + Circuit Breaker + Bulkhead"| P1
    M -->|"RestClient @LoadBalanced<br/>Retry + Circuit Breaker + Bulkhead"| P2

    P1 --> DBP[("MariaDB<br/>db_planos")]
    P2 --> DBP
    M --> DBM[("MariaDB<br/>db_matriculas")]

    GW -.->|registro e consulta| EU[("eureka-server :8761")]
    P1 -.->|heartbeat 10s| EU
    P2 -.->|heartbeat 10s| EU
    M -.->|registro e consulta| EU
```

## Fluxo de uma matrícula

```mermaid
sequenceDiagram
    participant C as Cliente
    participant G as api-gateway
    participant M as matriculas-service
    participant P as planos-service

    C->>G: POST /api/matriculas
    G->>M: POST /matriculas
    M->>M: O aluno existe e não tem matrícula ativa?
    M->>P: GET /planos/{id}
    P-->>M: plano, preço e modalidades
    M->>M: O plano está ativo e inclui a modalidade?
    M->>P: PUT /interno/modalidades/{id}/reservas/{codigo}
    alt há vaga
        P-->>M: 200
        M->>M: Grava matrícula e mensalidades
        M-->>C: 201 Created
    else modalidade lotada
        P-->>M: 409
        M-->>C: 409 Conflict
    end
```

Se a gravação falhar depois da reserva, o `matriculas-service` devolve a vaga (compensação).

## Fronteiras dos serviços (Bounded Contexts)

| Contexto | Serviço | É dono de | Pergunta que responde |
|---|---|---|---|
| Oferta | `planos-service` | Planos, preços, modalidades, instrutores e vagas | O que a academia vende e quanto cabe? |
| Relacionamento com o aluno | `matriculas-service` | Alunos, contratos, mensalidades e check-ins | Quem é o aluno, o que contratou e está em dia? |

**Por que dividir assim**

- **Mudam por motivos diferentes.** A oferta muda quando a gerência cria um plano ou uma turma. O outro lado muda todo dia, a cada matrícula, pagamento e check-in.
- **Têm cargas diferentes.** O catálogo é consultado por todos, por isso é ele que roda em duas instâncias.
- **A vaga pertence à oferta.** Só o `planos-service` conhece a capacidade da turma, então só ele decide se há lugar. O `matriculas-service` pede, não calcula.
- **O check-in fica com o aluno.** Ele depende da matrícula e do pagamento, não do catálogo. Assim a entrada na academia funciona mesmo com o `planos-service` fora do ar.

**O termo "plano" em cada contexto.** Na oferta, plano é um produto cujo preço pode mudar. Na matrícula, é o contrato assinado: nome, preço e limite de check-ins são copiados no dia da matrícula e não mudam mais.

Nenhum serviço acessa o banco do outro. O usuário de banco de cada um nem tem permissão para isso.

## Endpoints

Todos passam pelo gateway, em `http://localhost:8080`.

### planos-service

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/planos` | Lista os planos |
| GET | `/api/planos/{id}` | Busca um plano e suas modalidades |
| POST | `/api/planos` | Cria um plano |
| PUT | `/api/planos/{id}` | Atualiza um plano |
| DELETE | `/api/planos/{id}` | Exclui um plano |
| GET | `/api/modalidades` | Lista as modalidades com vagas ocupadas e livres |
| GET | `/api/modalidades/{id}` | Busca uma modalidade |
| POST | `/api/modalidades` | Cria uma modalidade |
| PUT | `/api/modalidades/{id}` | Atualiza (o total de vagas não pode ficar abaixo do já ocupado) |
| DELETE | `/api/modalidades/{id}` | Exclui, se não estiver em uso |
| GET | `/api/instrutores` | Lista os instrutores |
| GET | `/api/instrutores/{id}` | Busca um instrutor |
| POST | `/api/instrutores` | Cria um instrutor |
| PUT | `/api/instrutores/{id}` | Atualiza um instrutor |
| DELETE | `/api/instrutores/{id}` | Exclui, se não der aula em nenhuma modalidade |

Dois endpoints são internos e **não têm rota no gateway**. Só o `matriculas-service` os chama:

| Método | Rota | Descrição |
|---|---|---|
| PUT | `/interno/modalidades/{id}/reservas/{codigo}` | Ocupa uma vaga |
| DELETE | `/interno/reservas/{codigo}` | Libera uma vaga |

### matriculas-service

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/alunos` | Lista os alunos |
| GET | `/api/alunos/{id}` | Busca um aluno |
| POST | `/api/alunos` | Cadastra um aluno |
| PUT | `/api/alunos/{id}` | Atualiza um aluno |
| DELETE | `/api/alunos/{id}` | Exclui, se nunca teve matrícula |
| GET | `/api/matriculas?alunoId=&status=` | Lista as matrículas, com filtros opcionais |
| GET | `/api/matriculas/{id}` | Busca uma matrícula |
| POST | `/api/matriculas` | Matricula: valida o plano, reserva a vaga e gera as mensalidades |
| PUT | `/api/matriculas/{id}` | Altera o objetivo e o dia de vencimento |
| POST | `/api/matriculas/{id}/cancelamento` | Cancela e devolve a vaga |
| DELETE | `/api/matriculas/{id}` | Exclui uma matrícula cancelada ou encerrada |
| GET | `/api/matriculas/{id}/mensalidades` | Lista as mensalidades |
| PATCH | `/api/mensalidades/{id}/pagar` | Registra o pagamento |
| GET | `/api/matriculas/{id}/checkins` | Lista os check-ins |
| POST | `/api/matriculas/{id}/checkins` | Registra a entrada do aluno |
| GET | `/api/matriculas/consultar-plano/{planoId}` | Consulta o plano via `planos-service` (mostra o balanceamento e o fallback) |

### Códigos de erro

Todos os erros usam o formato Problem Details (RFC 9457), com `title`, `status`, `detail`, `timestamp` e `correlationId`.

| Código | Quando acontece |
|---|---|
| 400 | Campo inválido (lista `erros` por campo) ou JSON malformado |
| 404 | O registro não existe |
| 409 | Conflito com o estado atual: sem vaga, CPF repetido, aluno já matriculado |
| 422 | Regra da academia: plano inativo, mensalidade vencida, limite semanal |
| 503 | O `planos-service` está fora do ar e a operação depende dele |
