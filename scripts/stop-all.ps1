# Encerra os servicos deste projeto (e somente eles).
. "$PSScriptRoot\_comum.ps1"
$processos = @(Get-ProcessosDoProjeto)
foreach ($p in $processos) {
    Write-Host "Encerrando PID $($p.ProcessId)..." -ForegroundColor Yellow
    Stop-Process -Id $p.ProcessId -Force -ErrorAction SilentlyContinue
}
Write-Host "$($processos.Count) processo(s) encerrado(s)." -ForegroundColor Green
