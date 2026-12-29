# Compila os quatro servicos e executa os testes automatizados.
#   -SemTestes   apenas compila
param([switch]$SemTestes)
$ErrorActionPreference = 'Stop'
. "$PSScriptRoot\_comum.ps1"
Get-Java | Out-Null

if (Get-ProcessosDoProjeto) { throw 'Ha servicos em execucao. Rode antes: .\scripts\stop-all.ps1' }
$opcoes = @('-q', '-B')
if ($SemTestes) { $opcoes += '-DskipTests' }

foreach ($servico in 'eureka-server', 'planos-service', 'matriculas-service', 'api-gateway') {
    Write-Host "Compilando $servico..." -ForegroundColor Cyan
    Push-Location $Raiz
    try { & .\mvnw.cmd @opcoes -f "$servico\pom.xml" clean package } finally { Pop-Location }
    if ($LASTEXITCODE -ne 0) { throw "Falha ao compilar $servico" }
}
Write-Host 'Todos os servicos foram compilados.' -ForegroundColor Green
