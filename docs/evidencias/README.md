# Evidências de execução

A saída completa dos testes está em [saida-test-api.txt](saida-test-api.txt). O arquivo é refeito a cada execução de `.\scripts\test-api.ps1`, portanto os tempos podem mudar.

## 1. Eureka com as instâncias registradas

O `planos-service` aparece com duas instâncias, nas portas 8081 e 8091.

![Painel do Eureka](eureka.png)

## 2. Swagger agregado no gateway

Um único endereço (`localhost:8080/swagger-ui.html`) mostra os contratos dos dois serviços.

![Swagger do planos-service](swagger-planos.png)

![Swagger do matriculas-service](swagger-matriculas.png)

## 3. Round-robin

Seis chamadas seguidas alternam entre as instâncias, tanto pelo gateway quanto na chamada entre serviços:

```text
Gateway -> planos-service:            8081 -> 8091 -> 8081 -> 8091 -> 8081 -> 8091
matriculas-service -> planos-service: 8081 -> 8091 -> 8081 -> 8091 -> 8081 -> 8091
```

## 4. Resposta de erro padronizada

Cadastro de aluno com campos inválidos (HTTP 400):

```json
{
  "detail": "Um ou mais campos são inválidos.",
  "instance": "/alunos",
  "status": 400,
  "title": "Erro de validação",
  "timestamp": "2026-12-29T19:07:14.270177300Z",
  "correlationId": "d0192e29-4113-4362-b77f-4eeed0fc73bc",
  "erros": [
    {
      "mensagem": "CPF inválido",
      "campo": "cpf"
    },
    {
      "mensagem": "O nome é obrigatório",
      "campo": "nome"
    },
    {
      "mensagem": "Informe o CPF com 11 dígitos, sem pontos nem traço",
      "campo": "cpf"
    },
    {
      "mensagem": "E-mail inválido",
      "campo": "email"
    }
  ]
}
```

Matrícula em modalidade lotada (HTTP 409):

```json
{
  "detail": "Não há vagas livres na modalidade 'Pilates Solo'.",
  "instance": "/matriculas",
  "status": 409,
  "title": "Conflito",
  "timestamp": "2026-12-29T19:07:14.148177600Z",
  "correlationId": "demo-evidencia-1"
}
```

## 5. Logs com correlação

A mesma requisição acima, vista nos logs dos três serviços pelo id `demo-evidencia-1`:

```text
16:07:14.0010 INFO 11340 --- [api-gateway] [ctor-http-nio-2] b.e.p.a.gateway.CorrelationIdFilter : [demo-evidencia-1] POST /api/matriculas
16:07:14.0190 INFO 8568 --- [matriculas-service] [mcat-handler-86] [demo-evidencia-1] b.e.p.a.matriculas.client.PlanosClient : Consultando o plano 3 no planos-service
16:07:14.0520 INFO 1492 --- [planos-service] [omcat-handler-5] [demo-evidencia-1] b.e.p.a.planos.config.RequisicaoFilter : GET /planos/3 -> 200
16:07:14.0580 INFO 8568 --- [matriculas-service] [mcat-handler-86] [demo-evidencia-1] b.e.p.a.matriculas.client.PlanosClient : Reservando vaga na modalidade 2 (reserva cdb27a0f-74aa-4864-a3cd-f00cc055a791)
16:07:14.1420 INFO 6204 --- [planos-service] [omcat-handler-6] [demo-evidencia-1] b.e.p.a.planos.config.RequisicaoFilter : PUT /interno/modalidades/2/reservas/cdb27a0f-74aa-4864-a3cd-f00cc055a791 -> 409
16:07:14.1500 INFO 8568 --- [matriculas-service] [mcat-handler-86] [demo-evidencia-1] b.e.p.a.m.config.RequisicaoFilter : POST /matriculas -> 409
```

## 6. Experimento de caos

**Hipótese:** a queda de uma instância do `planos-service` não é percebida pelo cliente. A queda das duas degrada o sistema, mas não o derruba.

| Etapa | O que foi feito | Resultado observado |
|---|---|---|
| 1 | Encerrada só a instância 8081 | 4 de 4 consultas responderam 200, pela 8091. As que tentaram a 8081 primeiro levaram cerca de 600 ms, por causa da espera do Retry |
| 2 | Encerrada também a 8091 | As consultas responderam 200 com o plano do cache (`CACHE-LOCAL`) |
| 3 | Consultas repetidas | Na 2ª, o Circuit Breaker abriu. O tempo caiu de 1614 ms para 48 ms, pois a rede nem é mais tentada |
| 4 | Nova matrícula durante a queda | Negada com 503 e `Retry-After: 15`. Nada foi gravado |
| 5 | Check-in durante a queda | Aceito (201): não depende do `planos-service` |
| 6 | Cancelamento durante a queda | Aceito (200), com a vaga marcada para liberação posterior |
| 7 | As duas instâncias voltaram | O circuito fechou sozinho e a vaga pendente foi liberada sem intervenção |

Trecho da saída:

```text
--- 7.1 Derruba so a instancia 8081
        HTTP 200 em 91 ms | origem: planos-service:8091
        HTTP 200 em 581 ms | origem: planos-service:8091
        HTTP 200 em 605 ms | origem: planos-service:8091
        HTTP 200 em 605 ms | origem: planos-service:8091
--- 7.2 Derruba tambem a 8091: o planos-service saiu do ar
        chamada 1: HTTP 200 em 1614 ms | origem: CACHE-LOCAL | circuito: CLOSED
        chamada 2: HTTP 200 em 581 ms | origem: CACHE-LOCAL | circuito: OPEN
        chamada 3: HTTP 200 em 59 ms | origem: CACHE-LOCAL | circuito: OPEN
        chamada 4: HTTP 200 em 48 ms | origem: CACHE-LOCAL | circuito: OPEN
        chamada 5: HTTP 200 em 48 ms | origem: CACHE-LOCAL | circuito: OPEN
```

**O que o experimento ensinou:** na primeira versão, o circuito abria com 50% de falhas, e perder uma única instância já o abria. O limite passou para 70% (ver a decisão 7 em [decisoes.md](../decisoes.md)).

## 7. Concorrência

Seis alunos pediram as duas últimas vagas ao mesmo tempo: `201, 201, 409, 409, 409, 409`. A ocupação final foi de 2 em 2.
