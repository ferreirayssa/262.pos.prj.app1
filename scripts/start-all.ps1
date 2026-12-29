# Sobe tudo na ordem Eureka -> servicos -> gateway, esperando a saude de cada um.
$ErrorActionPreference = 'Stop'
. "$PSScriptRoot\_comum.ps1"

# Os servicos de uma mesma etapa nao dependem entre si e sobem juntos
$etapas = @(
    @{ Nome = '1/3 Eureka'; Servicos = @(, @('eureka-server', 8761)) },
    @{ Nome = '2/3 Servicos de dominio'; Servicos = @(@('planos-service', 8081), @('planos-service', 8091), @('matriculas-service', 8082)) },
    @{ Nome = '3/3 Gateway'; Servicos = @(, @('api-gateway', 8080)) }
)
foreach ($etapa in $etapas) {
    Write-Host $etapa.Nome -ForegroundColor Cyan
    foreach ($s in $etapa.Servicos) { Start-Servico $s[0] $s[1] }
    foreach ($s in $etapa.Servicos) {
        Wait-Saude $s[0] $s[1]
        Write-Host "    $($s[0]) (porta $($s[1])) OK" -ForegroundColor Green
    }
}

Write-Host 'Aguardando o gateway enxergar os servicos no Eureka...' -ForegroundColor Cyan
$limite = (Get-Date).AddSeconds(60)
do {
    Start-Sleep -Seconds 1
    $a = curl.exe -s -o NUL -w '%{http_code}' -m 5 http://127.0.0.1:8080/api/planos
    $b = curl.exe -s -o NUL -w '%{http_code}' -m 5 http://127.0.0.1:8080/api/alunos
} until (($a -eq '200' -and $b -eq '200') -or (Get-Date) -gt $limite)
if ($a -ne '200' -or $b -ne '200') { throw "O gateway ainda nao responde (planos=$a, alunos=$b). Veja a pasta logs." }

Write-Host ''
Write-Host 'Tudo no ar!' -ForegroundColor Green
Write-Host '  Eureka:  http://localhost:8761'
Write-Host '  Swagger: http://localhost:8080/swagger-ui.html'
Write-Host '  Logs:    pasta logs\'
