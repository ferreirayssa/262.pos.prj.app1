# Funcoes usadas pelos outros scripts. Sem acentos de proposito: o Windows PowerShell 5.1
# le arquivos sem BOM como ANSI e exibiria os acentos errados.
$Raiz = Split-Path $PSScriptRoot -Parent

function Get-Java {
    # Prefere o JAVA_HOME; senao, usa o java do PATH. Exige versao 21 ou superior.
    $java = 'java'
    if ($env:JAVA_HOME) {
        $candidato = Join-Path $env:JAVA_HOME 'bin\java.exe'
        if (Test-Path -LiteralPath $candidato) { $java = $candidato }
    }
    if (-not (Get-Command $java -ErrorAction SilentlyContinue)) {
        throw 'Java nao encontrado. Instale o JDK 21 e defina o JAVA_HOME (veja o README).'
    }
    $texto = (& cmd /c "`"$java`" -version 2>&1") -join ' '
    if ($texto -notmatch 'version "(\d+)' -or [int]$Matches[1] -lt 21) {
        throw "E preciso Java 21 ou superior. Encontrado: $texto"
    }
    return $java
}

function Test-Saude([int]$Porta) {
    $corpo = curl.exe -s -m 2 "http://127.0.0.1:$Porta/actuator/health"
    return ("$corpo" -match '^\{[^{]*"status":"UP"' -or "$corpo" -match '"status":"UP"\}?$')
}

function Wait-Saude([string]$Nome, [int]$Porta, [int]$Segundos = 120) {
    $limite = (Get-Date).AddSeconds($Segundos)
    while ((Get-Date) -lt $limite) {
        if (Test-Saude $Porta) { return }
        Start-Sleep -Milliseconds 700
    }
    throw "$Nome nao ficou saudavel em $Segundos s. Veja logs\$Nome-$Porta.log"
}

function Start-Servico([string]$Nome, [int]$Porta) {
    # Inicia o jar em segundo plano, com o log em logs\<nome>-<porta>.log
    $jar = Join-Path $Raiz "$Nome\target\$Nome.jar"
    if (-not (Test-Path -LiteralPath $jar)) { throw "Falta $jar. Rode antes: .\scripts\build-all.ps1" }
    if (Get-NetTCPConnection -LocalPort $Porta -State Listen -ErrorAction SilentlyContinue) {
        throw "A porta $Porta ja esta em uso. Rode .\scripts\stop-all.ps1 ou feche o programa que a ocupa."
    }
    $logs = Join-Path $Raiz 'logs'
    New-Item -ItemType Directory -Force -Path $logs | Out-Null
    # Opcoes que priorizam subir rapido e gastar pouca memoria (sao 5 JVMs na mesma maquina)
    $jvm = '-Xmx192m -XX:+UseSerialGC -XX:TieredStopAtLevel=1'
    $argumentos = "$jvm -Dfile.encoding=UTF-8 -jar `"$jar`" --server.port=$Porta"
    Start-Process -FilePath (Get-Java) -ArgumentList $argumentos -WindowStyle Hidden `
        -RedirectStandardOutput (Join-Path $logs "$Nome-$Porta.log") `
        -RedirectStandardError (Join-Path $logs "$Nome-$Porta.erro.log")
}

function Get-ProcessosDoProjeto([string]$Filtro = '') {
    # Somente processos java que executam um jar desta pasta: nunca atinge outros programas
    Get-CimInstance Win32_Process -Filter "Name = 'java.exe'" | Where-Object {
        $_.CommandLine -and $_.CommandLine.Contains("$Raiz\") -and
        $_.CommandLine.Contains('.jar') -and $_.CommandLine.Contains($Filtro)
    }
}
