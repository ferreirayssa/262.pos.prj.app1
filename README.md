# Academia Microservices

**Tema escolhido:** 5. Academia e planos de treino
**Disciplina:** Projeto Aplicado I: Arquitetura de Infraestrutura Escalável
**Entrega:** 262.pos.prj.app1

## Integrantes

| Nome completo | Matrícula |
|---|---|
| Rayssa Ferreira da Silva | 6924106480 |

## Resumo do sistema

Sistema de uma academia dividido em microsserviços. O aluno se matricula em um plano e escolhe uma modalidade. A matrícula só é aceita se o plano estiver ativo e houver vaga na modalidade. Depois, o sistema controla as mensalidades e os check-ins.

| Serviço | Porta | Responsabilidade | Banco |
|---|---|---|---|
| `eureka-server` | 8761 | Service Registry: sabe onde está cada instância | não tem |
| `planos-service` (Serviço A) | 8081 e 8091 | Planos, modalidades, instrutores e vagas | `db_planos` |
| `matriculas-service` (Serviço B) | 8082 | Alunos, matrículas, mensalidades e check-ins | `db_matriculas` |
| `api-gateway` | 8080 | Entrada única, rotas `lb://` e Swagger agregado | não tem |

## Pré-requisitos

| Ferramenta | Versão |
|---|---|
| Windows 10 ou 11 com PowerShell | 5.1 ou 7 |
| JDK | 21 |
| MariaDB Server | 11.4 |
| Maven | não precisa instalar: o `mvnw.cmd` do projeto baixa a versão 3.10.2 |

Para instalar o que faltar, em um PowerShell como Administrador:

```powershell
winget install --id EclipseAdoptium.Temurin.21.JDK -e
winget install --id MariaDB.Server -e --version 11.4.3.0 --interactive
```

O instalador do MariaDB abre uma janela. Nela, defina e guarde a senha do `root` e mantenha a porta 3306. Depois de instalar, feche e abra o PowerShell.

## Passo a passo no PowerShell

Execute tudo na raiz do projeto (a pasta deste README).

```powershell
# 0. Libera a execução de scripts só nesta janela
Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass

# Usa o JDK 21 nesta janela, mesmo que haja outro Java no computador
$env:JAVA_HOME = (Get-ChildItem "C:\Program Files\Eclipse Adoptium\jdk-21*" | Select-Object -Last 1).FullName

# 1. Cria bancos, usuários, tabelas e dados de exemplo (pede a senha do root)
.\scripts\setup-db.ps1

# 2. Compila os quatro serviços e roda os testes JUnit
.\scripts\build-all.ps1

# 3. Sobe tudo: Eureka, depois os serviços, depois o gateway
.\scripts\start-all.ps1

# 4. Testa a API e executa o experimento de caos
.\scripts\test-api.ps1

# 5. Encerra tudo
.\scripts\stop-all.ps1
```

Os serviços rodam em segundo plano e gravam os logs na pasta `logs\`.

Comandos opcionais:

| Comando | Para quê |
|---|---|
| `.\scripts\setup-db.ps1 -Reset` | Apagar os dados e recarregar os exemplos |
| `.\scripts\test-api.ps1 -SemCaos` | Testar sem derrubar o `planos-service` |
| `.\scripts\build-all.ps1 -SemTestes` | Compilar mais rápido |
| `.\scripts\empacotar.ps1` | Gerar o arquivo `262.pos.prj.app1.zip` da entrega |

Se preferir criar o banco sem o script PowerShell: `mysql -u root -p --default-character-set=utf8mb4 -e "SOURCE scripts/setup-db.sql"`.

### Usuários e senhas do banco

São credenciais de laboratório, criadas por `scripts\init-db.sql`. Cada usuário só lê e grava dados no banco do próprio serviço.

| Serviço | Usuário | Senha |
|---|---|---|
| `planos-service` | `user_planos` | `planos_lab_123` |
| `matriculas-service` | `user_matriculas` | `matriculas_lab_123` |

Para usar outros valores, altere os usuários no MariaDB e defina as variáveis de ambiente antes do `start-all.ps1`: `DB_PORT`, `DB_PLANOS_USER`, `DB_PLANOS_PASSWORD`, `DB_MATRICULAS_USER` e `DB_MATRICULAS_PASSWORD`.

## Como acessar

| O quê | Endereço |
|---|---|
| Painel do Eureka | http://localhost:8761 |
| Swagger agregado | http://localhost:8080/swagger-ui.html |
| Planos | http://localhost:8080/api/planos |
| Modalidades e vagas | http://localhost:8080/api/modalidades |
| Matrículas | http://localhost:8080/api/matriculas |
| Estado do Circuit Breaker | http://localhost:8082/actuator/circuitbreakers |

Exemplo de matrícula:

```powershell
$corpo = @{ alunoId = 6; planoId = 2; modalidadeId = 3; diaVencimento = 10; objetivo = "Condicionamento" } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:8080/api/matriculas" -Method Post -Body $corpo -ContentType "application/json"
```

A lista completa de endpoints está em [docs/arquitetura.md](docs/arquitetura.md#endpoints).

## Documentação

Pasta [docs](docs/):

- [apresentacao-projeto.docx](docs/apresentacao-projeto.docx): visão geral do projeto em 5 páginas
- [arquitetura.md](docs/arquitetura.md): diagrama, fronteiras dos serviços e endpoints
- [modelo-dados.md](docs/modelo-dados.md): diagrama ER de cada banco
- [decisoes.md](docs/decisoes.md): decisões, trade-offs, troubleshooting e divisão de tarefas
- [evidencias](docs/evidencias/README.md): prints, saída dos testes e experimento de caos

## Limitações conhecidas e melhorias futuras

- **Sem autenticação.** Qualquer cliente local acessa os dados dos alunos. O próximo passo seria validar um token no gateway.
- **Um único Eureka, um único gateway e um único `matriculas-service`.** Se um deles cair, não há substituto.
- **As duas instâncias do `planos-service` usam o mesmo banco**, que é um ponto único de falha.
- **O cache de planos fica na memória.** Ele se perde quando o `matriculas-service` reinicia.
- **Vaga presa em um caso raro.** Se o `matriculas-service` for encerrado entre reservar a vaga e gravar a matrícula, a vaga fica ocupada sem dono. Uma rotina de conferência entre os dois serviços resolveria.
- **O esquema do banco não tem versões.** Uma ferramenta como o Flyway permitiria evoluir as tabelas com segurança.
- **Sem contêineres.** Empacotar os serviços com Docker facilitaria a instalação. Não foi feito porque o enunciado exige execução direta no Windows.
