# Gera 262.pos.prj.app1.zip na raiz do projeto, sem target, logs, .git e afins.
$ErrorActionPreference = 'Stop'
. "$PSScriptRoot\_comum.ps1"
Add-Type -AssemblyName System.IO.Compression, System.IO.Compression.FileSystem

if (Select-String -Path "$Raiz\README.md", "$Raiz\docs\decisoes.md" -Pattern 'PREENCHER' -CaseSensitive -Quiet) {
    Write-Warning 'Ainda ha campos PREENCHER no README.md ou em docs\decisoes.md (nomes, matriculas, divisao de tarefas).'
}
$destino = Join-Path $Raiz '262.pos.prj.app1.zip'
Remove-Item -LiteralPath $destino -ErrorAction SilentlyContinue
$ignorar = '(^|\\)(target|logs|\.git|\.idea|\.vscode|venv)\\|\.(zip|jar|class|log|iml)$|application-local\.properties$|(^|\\)~\$'

$total = 0
$zip = [IO.Compression.ZipFile]::Open($destino, 'Create')
try {
    Get-ChildItem -LiteralPath $Raiz -Recurse -File -Force | ForEach-Object {
        $relativo = $_.FullName.Substring($Raiz.Length + 1)
        if ($relativo -notmatch $ignorar) {
            [void][IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip, $_.FullName, $relativo.Replace('\', '/'))
            $total++
        }
    }
} finally { $zip.Dispose() }
Write-Host "Criado $destino com $total arquivos." -ForegroundColor Green
