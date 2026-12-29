# Cria bancos, usuarios, tabelas e dados de exemplo no MariaDB local.
#   .\scripts\setup-db.ps1          cria tudo (pode repetir sem duplicar)
#   .\scripts\setup-db.ps1 -Reset   apaga os dados e recarrega os exemplos
param([switch]$Reset, [string]$Usuario = 'root')
$ErrorActionPreference = 'Stop'
. "$PSScriptRoot\_comum.ps1"

$cliente = (Get-Command mariadb, mysql -ErrorAction SilentlyContinue | Select-Object -First 1).Source
if (-not $cliente) {
    $cliente = Get-ChildItem 'C:\Program Files\MariaDB*\bin\mariadb.exe', 'C:\Program Files\MariaDB*\bin\mysql.exe' `
        -ErrorAction SilentlyContinue | Select-Object -First 1 -ExpandProperty FullName
}
if (-not $cliente) { throw 'Cliente do MariaDB nao encontrado. Instale o MariaDB (veja o README).' }

$porta = if ($env:DB_PORT) { $env:DB_PORT } else { '3306' }
$script = if ($Reset) { 'reset-db.sql' } else { 'setup-db.sql' }

# O proprio cliente le os arquivos (SOURCE). Passar por Get-Content | mysql estragaria os acentos.
# A senha e pedida pelo cliente; em automacao, pode vir da variavel MYSQL_PWD.
$argumentos = @('-h', 'localhost', '-P', $porta, '-u', $Usuario, '--default-character-set=utf8mb4')
if (-not $env:MYSQL_PWD) { $argumentos += '-p' }
Push-Location $Raiz
try {
    & $cliente @argumentos -e "SOURCE scripts/$script"
    if ($LASTEXITCODE -ne 0) { throw 'O MariaDB recusou a execucao. Confira a senha e se o servico esta iniciado.' }
} finally { Pop-Location }
Write-Host 'Banco pronto.' -ForegroundColor Green
