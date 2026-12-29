# Colecao de testes da API, sempre pelo gateway: caminho feliz, erros, regras,
# concorrencia, round-robin e o experimento de caos.
#   .\scripts\test-api.ps1            tudo (de 1 a 3 minutos)
#   .\scripts\test-api.ps1 -SemCaos   pula a parte que derruba o planos-service
# A saida tambem e gravada em docs\evidencias\saida-test-api.txt
param([switch]$SemCaos)
$ErrorActionPreference = 'Stop'
. "$PSScriptRoot\_comum.ps1"
[Console]::OutputEncoding = [Text.Encoding]::UTF8

$Api = 'http://127.0.0.1:8080/api'
$Tmp = Join-Path ([IO.Path]::GetTempPath()) "academia-$PID"
New-Item -ItemType Directory -Force -Path $Tmp | Out-Null
$Utf8 = New-Object Text.UTF8Encoding $false
$Evidencia = Join-Path $Raiz 'docs\evidencias\saida-test-api.txt'
New-Item -ItemType Directory -Force -Path (Split-Path $Evidencia) | Out-Null
[IO.File]::WriteAllText($Evidencia, "Execucao de $(Get-Date -Format 'dd/MM/yyyy HH:mm:ss')`r`n", $Utf8)
$script:Ok = 0
$script:Falhas = 0

function Escrever([string]$Texto, [string]$Cor = 'Gray') {
    Write-Host $Texto -ForegroundColor $Cor
    [IO.File]::AppendAllText($Evidencia, "$Texto`r`n", $Utf8)
}
function Titulo([string]$Texto) { Escrever ''; Escrever "=== $Texto ===" 'Cyan' }

function Api([string]$Metodo, [string]$Caminho, $Corpo = $null) {
    # curl.exe devolve o status sem lancar excecao em 4xx/5xx, no PowerShell 5.1 e no 7
    $url = if ($Caminho.StartsWith('http')) { $Caminho } else { "$Api$Caminho" }
    $opcoes = @('-s', '-m', '30', '-X', $Metodo, '-o', "$Tmp\corpo", '-D', "$Tmp\headers", '-w', '%{http_code}')
    if ($null -ne $Corpo) {
        $json = if ($Corpo -is [string]) { $Corpo } else { $Corpo | ConvertTo-Json -Depth 5 }
        [IO.File]::WriteAllText("$Tmp\envio", $json, $Utf8)
        $opcoes += @('-H', 'Content-Type: application/json', '--data-binary', "@$Tmp\envio")
    }
    Remove-Item "$Tmp\corpo", "$Tmp\headers" -ErrorAction SilentlyContinue
    $relogio = [Diagnostics.Stopwatch]::StartNew()
    $status = [int](& curl.exe @opcoes $url)
    $relogio.Stop()
    $texto = if (Test-Path "$Tmp\corpo") { [IO.File]::ReadAllText("$Tmp\corpo", $Utf8) } else { '' }
    $headers = @{}
    if (Test-Path "$Tmp\headers") {
        foreach ($linha in [IO.File]::ReadAllLines("$Tmp\headers")) {
            if ($linha -match '^([^:]+):\s*(.*)$') { $headers[$Matches[1].ToLower()] = $Matches[2] }
        }
    }
    $dados = $null
    if ($texto) { try { $dados = $texto | ConvertFrom-Json } catch { } }
    [pscustomobject]@{ Status = $status; Dados = $dados; Texto = $texto; Headers = $headers; Ms = $relogio.ElapsedMilliseconds }
}

function Conferir([string]$Nome, [bool]$Condicao, [string]$Detalhe = '') {
    if ($Condicao) { $script:Ok++; Escrever "[OK]    $Nome" 'Green' }
    else { $script:Falhas++; Escrever "[FALHA] $Nome" 'Red' }
    if ($Detalhe) { Escrever "        $Detalhe" 'DarkGray' }
}
function Esperar([string]$Nome, $Resposta, [int]$Status) {
    $detalhe = "HTTP $($Resposta.Status)"
    if ($Resposta.Status -ge 400 -and $Resposta.Dados.detail) { $detalhe += " | $($Resposta.Dados.detail)" }
    Conferir $Nome ($Resposta.Status -eq $Status) $detalhe
}
function Circuito { (Api GET 'http://127.0.0.1:8082/actuator/circuitbreakers').Dados.circuitBreakers.planosService.state }

function Novo-Cpf {
    $d = @(1..9 | ForEach-Object { Get-Random -Maximum 10 })
    foreach ($n in 10, 11) {
        $soma = 0
        for ($i = 0; $i -lt $d.Count; $i++) { $soma += $d[$i] * ($n - $i) }
        $d += ($soma * 10 % 11) % 10
    }
    -join $d
}
function Novo-Aluno([string]$Nome) {
    $cpf = Novo-Cpf
    @{ nome = $Nome; cpf = $cpf; email = "teste.$cpf@exemplo.com"; telefone = '(62) 90000-9999'; dataNascimento = '2000-01-15' }
}
$Sufixo = Get-Date -Format 'HHmmss'

try {
    # ---------------------------------------------------------------------------
    Titulo '1. Service Discovery e Swagger agregado'
    [xml]$apps = curl.exe -s http://127.0.0.1:8761/eureka/apps
    $instancias = @($apps.applications.application.instance | ForEach-Object { "$($_.instanceId) [$($_.status)]" } | Sort-Object)
    $instancias | ForEach-Object { Escrever "        $_" }
    Conferir 'Eureka tem 4 instancias, sendo 2 do planos-service' `
        ($instancias.Count -eq 4 -and @($instancias -like 'planos-service:*').Count -eq 2)
    $r = Api GET 'http://127.0.0.1:8080/v3/api-docs/planos'
    Conferir 'Contrato OpenAPI do planos-service pelo gateway' ($r.Status -eq 200 -and $r.Dados.info.title -like 'Planos*')
    $r = Api GET 'http://127.0.0.1:8080/v3/api-docs/matriculas'
    Conferir 'Contrato OpenAPI do matriculas-service pelo gateway' ($r.Status -eq 200 -and $r.Dados.info.title -like 'Matr*')
    $r = Api GET 'http://127.0.0.1:8080/v3/api-docs/swagger-config'
    Conferir 'Swagger UI do gateway lista os dois contratos' (@($r.Dados.urls).Count -eq 2)

    # ---------------------------------------------------------------------------
    Titulo '2. Load balancing (round-robin)'
    $portas = 1..6 | ForEach-Object { (Api GET '/planos/1').Headers['x-instance-port'] }
    Conferir 'Gateway -> planos-service alterna 8081 e 8091' `
        (@($portas | Where-Object { $_ -eq '8081' }).Count -eq 3 -and @($portas | Where-Object { $_ -eq '8091' }).Count -eq 3) ($portas -join ' -> ')
    $origens = 1..6 | ForEach-Object { (Api GET '/matriculas/consultar-plano/1').Dados.instanciaOrigem }
    Conferir 'matriculas-service -> planos-service (RestClient @LoadBalanced) alterna' `
        (@($origens -like '*8081').Count -eq 3 -and @($origens -like '*8091').Count -eq 3) ($origens -join ' -> ')

    # ---------------------------------------------------------------------------
    Titulo '3. CRUD'
    $instrutor = @{ nome = 'Instrutor de Teste'; cref = "$Sufixo-G/GO"; especialidade = 'Yoga'; ativo = $true }
    $r = Api POST '/instrutores' $instrutor; Esperar 'Criar instrutor' $r 201; $instrutorId = $r.Dados.id
    $instrutor.especialidade = 'Yoga e alongamento'
    $r = Api PUT "/instrutores/$instrutorId" $instrutor; Esperar 'Atualizar instrutor' $r 200

    $modalidade = @{ nome = "Yoga $Sufixo"; descricao = 'Turma de teste'; instrutorId = $instrutorId; vagasTotal = 1; ativa = $true }
    $r = Api POST '/modalidades' $modalidade; Esperar 'Criar modalidade' $r 201; $modalidadeId = $r.Dados.id
    $modalidade.vagasTotal = 2
    $r = Api PUT "/modalidades/$modalidadeId" $modalidade; Esperar 'Atualizar modalidade para 2 vagas' $r 200

    $plano = @{ nome = "Plano Teste $Sufixo"; valorMensal = 89.9; duracaoMeses = 3; limiteCheckinsSemana = 1; ativo = $true; modalidadeIds = @($modalidadeId) }
    $r = Api POST '/planos' $plano; Esperar 'Criar plano' $r 201; $planoId = $r.Dados.id
    $plano.valorMensal = 99.9
    $r = Api PUT "/planos/$planoId" $plano; Esperar 'Atualizar plano' $r 200
    $r = Api GET "/planos/$planoId"; Conferir 'Buscar plano atualizado' ($r.Dados.valorMensal -eq 99.9)

    $alunos = @()
    foreach ($n in 1..6) { $alunos += (Api POST '/alunos' (Novo-Aluno "Aluno Teste $n")).Dados }
    Conferir 'Criar 6 alunos' (@($alunos | Where-Object { $_.id }).Count -eq 6)
    $dados = @{ nome = 'Aluno Renomeado'; cpf = $alunos[0].cpf; email = $alunos[0].email; dataNascimento = '2000-01-15' }
    $r = Api PUT "/alunos/$($alunos[0].id)" $dados; Conferir 'Atualizar aluno' ($r.Dados.nome -eq 'Aluno Renomeado')
    Esperar 'Listar alunos' (Api GET '/alunos') 200

    # ---------------------------------------------------------------------------
    Titulo '4. Validacao e erros padronizados'
    $r = Api POST '/alunos' @{ nome = ''; cpf = '12345678900'; email = 'sem-arroba'; dataNascimento = '2999-01-01' }
    Esperar 'Aluno invalido' $r 400
    Escrever ("        " + (@($r.Dados.erros | ForEach-Object { "$($_.campo): $($_.mensagem)" }) -join ' | '))
    Conferir 'O erro aponta os 4 campos e traz o correlationId' (@($r.Dados.erros).Count -eq 4 -and $r.Dados.correlationId)
    Esperar 'JSON malformado' (Api POST '/alunos' '{ nome: ') 400
    Esperar 'ID que nao e numero' (Api GET '/planos/abc') 400
    Esperar 'Plano inexistente' (Api GET '/planos/99999') 404
    Esperar 'Metodo nao permitido' (Api DELETE '/planos') 405
    Esperar 'CPF repetido' (Api POST '/alunos' (@{ nome = 'Outro'; cpf = $alunos[0].cpf; email = "x$Sufixo@exemplo.com"; dataNascimento = '1990-01-01' })) 409
    Esperar 'Excluir instrutor que ainda da aula' (Api DELETE "/instrutores/$instrutorId") 409
    Esperar 'Endpoint interno nao e exposto pelo gateway' (Api DELETE '/interno/reservas/00000000-0000-4000-8000-000000000001') 404

    # ---------------------------------------------------------------------------
    Titulo '5. Regras de negocio'
    function Pedido($AlunoId, $PlanoId, $ModalidadeId) {
        @{ alunoId = $AlunoId; planoId = $PlanoId; modalidadeId = $ModalidadeId; diaVencimento = 10; objetivo = 'Teste' }
    }
    $a1 = $alunos[0].id
    Esperar 'Plano inativo' (Api POST '/matriculas' (Pedido $a1 6 1)) 422
    Esperar 'Plano inexistente' (Api POST '/matriculas' (Pedido $a1 99999 1)) 422
    Esperar 'Modalidade fora do plano' (Api POST '/matriculas' (Pedido $a1 1 5)) 422
    Esperar 'Modalidade suspensa' (Api POST '/matriculas' (Pedido $a1 3 6)) 422
    Esperar 'Modalidade lotada (Pilates Solo, 2 de 2 vagas)' (Api POST '/matriculas' (Pedido $a1 3 2)) 409

    $r = Api POST '/matriculas' (Pedido $a1 $planoId $modalidadeId)
    Esperar 'Matricular aluno' $r 201; $matriculaId = $r.Dados.id
    Conferir 'O valor contratado e o do plano' ($r.Dados.valorMensal -eq 99.9)
    $m = Api GET "/matriculas/$matriculaId/mensalidades"
    Conferir 'Gerou 3 mensalidades (plano de 3 meses)' (@($m.Dados).Count -eq 3) ((@($m.Dados | ForEach-Object { $_.vencimento })) -join ', ')
    Esperar 'Segunda matricula do mesmo aluno' (Api POST '/matriculas' (Pedido $a1 1 1)) 409
    Conferir 'A vaga foi ocupada' ((Api GET "/modalidades/$modalidadeId").Dados.vagasOcupadas -eq 1)

    Esperar 'Pagar mensalidade' (Api PATCH "/mensalidades/$($m.Dados[0].id)/pagar") 200
    Esperar 'Pagar a mesma mensalidade de novo' (Api PATCH "/mensalidades/$($m.Dados[0].id)/pagar") 409
    $r = Api PUT "/matriculas/$matriculaId" @{ diaVencimento = 20; objetivo = 'Flexibilidade' }
    Esperar 'Alterar dia de vencimento' $r 200
    Esperar 'Primeiro check-in da semana' (Api POST "/matriculas/$matriculaId/checkins") 201
    Esperar 'Check-in acima do limite semanal (1)' (Api POST "/matriculas/$matriculaId/checkins") 422
    Esperar 'Check-in com mensalidade vencida (matricula 2)' (Api POST '/matriculas/2/checkins') 422

    Esperar 'Excluir matricula ativa' (Api DELETE "/matriculas/$matriculaId") 409
    $r = Api POST "/matriculas/$matriculaId/cancelamento"
    Conferir 'Cancelar matricula libera a vaga na hora' ($r.Status -eq 200 -and $r.Dados.vagaLiberada) $r.Dados.mensagem
    Conferir 'A vaga voltou' ((Api GET "/modalidades/$modalidadeId").Dados.vagasOcupadas -eq 0)
    Esperar 'Cancelar de novo' (Api POST "/matriculas/$matriculaId/cancelamento") 409
    Esperar 'Excluir matricula cancelada' (Api DELETE "/matriculas/$matriculaId") 204

    # ---------------------------------------------------------------------------
    Titulo '6. Concorrencia: 6 alunos disputam 2 vagas ao mesmo tempo'
    $processos = foreach ($n in 0..5) {
        [IO.File]::WriteAllText("$Tmp\p$n.json", ((Pedido $alunos[$n].id $planoId $modalidadeId) | ConvertTo-Json), $Utf8)
        Start-Process curl.exe -PassThru -WindowStyle Hidden -RedirectStandardOutput "$Tmp\s$n.txt" -ArgumentList `
            "-s -m 30 -o `"$Tmp\r$n.json`" -w %{http_code} -H `"Content-Type: application/json`" --data-binary `"@$Tmp\p$n.json`" $Api/matriculas"
    }
    $processos | Wait-Process -Timeout 60
    $codigos = 0..5 | ForEach-Object { "$(Get-Content "$Tmp\s$_.txt")".Trim() }
    Conferir 'Exatamente 2 matriculas aceitas e 4 recusadas' `
        (@($codigos -eq '201').Count -eq 2 -and @($codigos -eq '409').Count -eq 4) ($codigos -join ', ')
    Conferir 'Ocupacao final: 2 de 2' ((Api GET "/modalidades/$modalidadeId").Dados.vagasOcupadas -eq 2)
    $aceitas = @(0..5 | Where-Object { $codigos[$_] -eq '201' } | ForEach-Object { [IO.File]::ReadAllText("$Tmp\r$_.json", $Utf8) | ConvertFrom-Json })
    $livre = $alunos[(0..5 | Where-Object { $codigos[$_] -eq '409' } | Select-Object -First 1)].id

    # ---------------------------------------------------------------------------
    if (-not $SemCaos) {
        Titulo '7. Experimento de caos'
        $limite = (Get-Date).AddSeconds(40)
        while ((Circuito) -ne 'CLOSED' -and (Get-Date) -lt $limite) { Api GET '/matriculas/consultar-plano/1' | Out-Null; Start-Sleep 1 }
        Conferir 'O circuito comeca fechado' ((Circuito) -eq 'CLOSED')
        Api GET "/matriculas/consultar-plano/$planoId" | Out-Null

        Escrever '--- 7.1 Derruba so a instancia 8081' 'Yellow'
        Get-ProcessosDoProjeto '--server.port=8081' | ForEach-Object { Stop-Process -Id $_.ProcessId -Force }
        $rs = 1..4 | ForEach-Object { Api GET "/matriculas/consultar-plano/$planoId" }
        $rs | ForEach-Object { Escrever "        HTTP $($_.Status) em $($_.Ms) ms | origem: $($_.Dados.instanciaOrigem)" }
        Conferir 'O Retry encontra a instancia 8091: o cliente nao percebe a queda' `
            (@($rs | Where-Object { $_.Status -eq 200 -and $_.Dados.instanciaOrigem -like '*8091' }).Count -eq 4)

        Escrever '--- 7.2 Derruba tambem a 8091: o planos-service saiu do ar' 'Yellow'
        Get-ProcessosDoProjeto '--server.port=8091' | ForEach-Object { Stop-Process -Id $_.ProcessId -Force }
        $rs = 1..5 | ForEach-Object {
            $x = Api GET "/matriculas/consultar-plano/$planoId"
            Escrever "        chamada $($_): HTTP $($x.Status) em $($x.Ms) ms | origem: $($x.Dados.instanciaOrigem) | circuito: $(Circuito)"
            $x
        }
        Conferir 'Consulta degradada: responde o plano do cache local' `
            (@($rs | Where-Object { $_.Status -eq 200 -and $_.Dados.instanciaOrigem -eq 'CACHE-LOCAL' }).Count -eq 5)
        Conferir 'O Circuit Breaker abriu' ((Circuito) -eq 'OPEN')
        Conferir 'Com o circuito aberto a resposta e imediata (fail fast)' ($rs[4].Ms -lt 500) "$($rs[0].Ms) ms na primeira chamada, $($rs[4].Ms) ms na ultima"

        $r = Api POST '/matriculas' (Pedido $livre $planoId $modalidadeId)
        Esperar 'Matricula nova e negada com seguranca' $r 503
        Conferir 'A resposta traz Retry-After' ($r.Headers['retry-after'] -eq '15')
        Esperar 'Check-in continua funcionando sem o planos-service' (Api POST "/matriculas/$($aceitas[0].id)/checkins") 201
        $r = Api POST "/matriculas/$($aceitas[0].id)/cancelamento"
        Conferir 'Cancelamento e aceito e a vaga fica pendente' ($r.Status -eq 200 -and -not $r.Dados.vagaLiberada) $r.Dados.mensagem

        Escrever '--- 7.3 Recuperacao: as duas instancias voltam' 'Yellow'
        Start-Servico 'planos-service' 8081; Start-Servico 'planos-service' 8091
        Wait-Saude 'planos-service' 8081; Wait-Saude 'planos-service' 8091
        $anterior = ''
        $limite = (Get-Date).AddSeconds(90)
        do {
            Start-Sleep -Milliseconds 800
            $x = Api GET "/matriculas/consultar-plano/$planoId"
            $estado = Circuito
            if ($estado -ne $anterior) { Escrever "        circuito: $estado | origem: $($x.Dados.instanciaOrigem)"; $anterior = $estado }
        } until (($estado -eq 'CLOSED' -and $x.Dados.instanciaOrigem -ne 'CACHE-LOCAL') -or (Get-Date) -gt $limite)
        Conferir 'O circuito fechou sozinho' ($estado -eq 'CLOSED')
        $limite = (Get-Date).AddSeconds(60)
        do { Start-Sleep -Seconds 1; $v = Api GET "/modalidades/$modalidadeId" } until ($v.Dados.vagasOcupadas -eq 1 -or (Get-Date) -gt $limite)
        Conferir 'A vaga pendente foi liberada automaticamente' ($v.Dados.vagasOcupadas -eq 1) "vagas ocupadas: $($v.Dados.vagasOcupadas)"
    }

    # ---------------------------------------------------------------------------
    Titulo '8. Limpeza dos dados de teste'
    foreach ($a in $aceitas) {
        Api POST "/matriculas/$($a.id)/cancelamento" | Out-Null
        Api DELETE "/matriculas/$($a.id)" | Out-Null
    }
    $codigos = @($alunos | ForEach-Object { (Api DELETE "/alunos/$($_.id)").Status })
    $codigos += (Api DELETE "/planos/$planoId").Status
    $codigos += (Api DELETE "/modalidades/$modalidadeId").Status
    $codigos += (Api DELETE "/instrutores/$instrutorId").Status
    Conferir 'Excluir alunos, plano, modalidade e instrutor' (@($codigos -eq 204).Count -eq 9) ($codigos -join ', ')
}
finally { Remove-Item -Recurse -Force $Tmp -ErrorAction SilentlyContinue }

Escrever ''
$cor = if ($script:Falhas) { 'Red' } else { 'Green' }
Escrever "Resultado: $($script:Ok) OK, $($script:Falhas) falha(s)" $cor
if ($script:Falhas) { exit 1 }
