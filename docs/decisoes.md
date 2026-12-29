# Decisões, troubleshooting e divisão de tarefas

## Decisões e trade-offs

### 1. Cenário de resiliência: cada operação reage de um jeito

Quando o `planos-service` cai, nem tudo precisa parar.

| Operação | Sem o `planos-service` | Motivo |
|---|---|---|
| Consultar plano | Responde a última versão conhecida, marcada com `CACHE-LOCAL` | Um dado um pouco antigo ainda ajuda quem só quer ver |
| Fazer matrícula | Nega com 503 e `Retry-After` | Sem confirmar preço e vaga, o contrato poderia sair errado |
| Cancelar matrícula | Aceita; a vaga é liberada depois | O aluno não pode ficar preso por um problema interno |
| Check-in e pagamento | Funcionam normalmente | Só usam dados do próprio `matriculas-service` |

**Custo:** a vaga de uma matrícula cancelada durante a queda demora a voltar (consistência eventual).

### 2. O fallback fica no `@Retry`, não no `@CircuitBreaker`

O manual coloca o `fallbackMethod` no `@CircuitBreaker`. O Resilience4j aplica o Retry por fora do Circuit Breaker. Com o fallback na camada de dentro, a falha vira uma resposta normal antes de chegar ao Retry, e nenhuma nova tentativa é feita. Por isso o fallback foi movido para o `@Retry`. O teste `PlanosClientTest` confirma que as três tentativas acontecem.

### 3. Reservar vaga pode ser repetido sem risco

O Retry pode repetir uma chamada que já tinha dado certo, mas cuja resposta se perdeu. Se cada chamada ocupasse uma vaga, um aluno ocuparia duas. Por isso o `matriculas-service` gera um código único por matrícula e usa `PUT` com esse código: repetir o pedido não ocupa outra vaga. A liberação segue a mesma ideia.

### 4. A última vaga não é vendida duas vezes

Conferir e ocupar a vaga acontecem na mesma transação, com a linha da modalidade bloqueada (`SELECT ... FOR UPDATE`). O bloqueio é no banco, então vale para as duas instâncias. O teste 6 do `test-api.ps1` comprova: 6 alunos simultâneos para 2 vagas resultam em 2 matrículas.

**Custo:** pedidos para a mesma modalidade esperam um pelo outro. Para uma academia, o volume é pequeno.

### 5. Sem transação entre os dois bancos

Uma matrícula grava nos dois serviços. Em vez de uma transação distribuída, usamos compensação: se a matrícula não puder ser gravada, a vaga é devolvida. A devolução é registrada na tabela `liberacoes_pendentes` e repetida a cada 15 segundos até funcionar.

### 6. Erros 4xx não abrem o circuito

"Plano inexistente" e "sem vaga" são respostas corretas de um serviço saudável. O Retry não as repete e o Circuit Breaker não as conta como falha.

### 7. O circuito abre com 70% de falhas, não com 50%

Quando só uma das duas instâncias cai, o round-robin continua a chamando até o Eureka removê-la (cerca de 30 s). Metade das tentativas falha, e o Retry resolve na outra instância. Com o limite de 50% do manual, o circuito abria mesmo assim e bloqueava um serviço que ainda funcionava. Isso apareceu no experimento de caos. Com 70%, ele só abre quando o serviço inteiro falha.

### 8. Bulkhead em vez de Time Limiter

O `@TimeLimiter` exige métodos assíncronos. O limite de tempo já existe no cliente HTTP (1 s para conectar, 3 s para responder), e chamadas acima de 2,5 s contam como lentas no Circuit Breaker. O Bulkhead completa a proteção: no máximo 10 chamadas simultâneas ao `planos-service`.

### 9. As tabelas são criadas pelos scripts, não pelo Hibernate

O manual usa `ddl-auto=update`. Aqui o valor é `validate`: o Hibernate só confere se as tabelas batem com o código. Com isso o usuário da aplicação não precisa de permissão para criar ou apagar tabelas.

### 10. Diferenças de versão em relação ao manual

Spring Boot 4.1.3 e Spring Cloud 2025.1.5 são os dos POMs do manual. O Resilience4j usa o módulo `resilience4j-spring-boot4`, próprio para o Spring Boot 4, com o `spring-boot-starter-aspectj`, porque o `spring-boot-starter-aop` não existe mais nessa versão.

### 11. Logs com correlação

O gateway cria um `X-Correlation-Id` para cada requisição, e os serviços o repassam e escrevem em cada linha de log. Para seguir uma requisição: `Select-String -Path logs\*.log -Pattern "<id>"`.

## Troubleshooting (Windows)

Problemas encontrados durante a construção.

| Problema | Causa | Solução |
|---|---|---|
| `mvn` não é reconhecido, mesmo com o Maven no `Path` | A pasta `bin` da instalação do Maven estava vazia | Usar o Maven Wrapper (`mvnw.cmd`), incluído no projeto |
| `java -version` mostrava o Java 23, e não o 21 | O instalador do outro JDK se colocou antes no `Path`, e o `JAVA_HOME` não estava definido | Definir o `JAVA_HOME` para o JDK 21. Os scripts dão preferência a ele |
| O circuito abria sozinho quando 6 alunos se matriculavam juntos | Com cerca de 700 MB de memória livre, algumas chamadas passavam do limite de 2 s, e a janela de 6 chamadas era sensível demais | JVMs mais leves (`-Xmx192m`, `SerialGC`, `TieredStopAtLevel=1`), limite de 3 s e janela de 10 chamadas |
| Eureka registrava `SocketTimeoutException` ao replicar | O endereço `127.0.0.1` não batia com o nome da máquina, então ele se via como outro servidor e tentava replicar para si mesmo | Definir `eureka.instance.hostname=127.0.0.1` |

Outros erros possíveis:

- **"A execução de scripts foi desabilitada":** rode `Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass`.
- **"A porta já está em uso":** rode `.\scripts\stop-all.ps1`. Se persistir, `Get-NetTCPConnection -LocalPort 8080` mostra o processo que a ocupa.
- **"Access denied for user":** o `setup-db.ps1` não foi executado ou a senha foi alterada.

## Divisão de tarefas

| Integrante | Responsabilidades |
|---|---|
| Rayssa Ferreira da Silva | Trabalho individual: todas as etapas do projeto |
