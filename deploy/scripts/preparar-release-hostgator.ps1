<#
.SYNOPSIS
  Compila o Flutter Web em modo release apontando para a API de producao, inclui o .htaccess
  e empacota tudo em um unico ZIP pronto para enviar no cPanel da HostGator (app.seudominio.com.br).

.EXAMPLE
  .\deploy\scripts\preparar-release-hostgator.ps1 -ApiUrl "https://api.seudominio.com.br"
#>
param(
    [Parameter(Mandatory = $true)]
    [string]$ApiUrl,

    [string]$FlutterBin = "C:\src\flutter\bin\flutter.bat"
)

$ErrorActionPreference = "Stop"

$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..\..")).Path
$mobileDir = Join-Path $repoRoot "mobile"
$htaccess = Join-Path $repoRoot "deploy\hostgator\.htaccess"
$outDir = Join-Path $repoRoot "deploy\out"
$zipPath = Join-Path $outDir "hostgator-app-web.zip"
$buildWebDir = Join-Path $mobileDir "build\web"

Write-Host "==> 1/3 Compilando Flutter Web para API: $ApiUrl" -ForegroundColor Cyan
Push-Location $mobileDir
try {
    & $FlutterBin build web --release "--dart-define=API_BASE_URL=$ApiUrl"
    if ($LASTEXITCODE -ne 0) {
        throw "Falha no flutter build web (codigo $LASTEXITCODE)."
    }
} finally {
    Pop-Location
}

Write-Host "==> 2/3 Copiando .htaccess da HostGator (HTTPS + SPA fallback + Gzip)" -ForegroundColor Cyan
Copy-Item -Path $htaccess -Destination (Join-Path $buildWebDir ".htaccess") -Force

Write-Host "==> 3/3 Gerando pacote ZIP pronto para upload no cPanel..." -ForegroundColor Cyan
New-Item -ItemType Directory -Path $outDir -Force | Out-Null
if (Test-Path $zipPath) {
    Remove-Item $zipPath -Force
}

# Usa .NET ZipFile para garantir que arquivos ocultos como .htaccess entrem no ZIP
Add-Type -AssemblyName System.IO.Compression.FileSystem
[System.IO.Compression.ZipFile]::CreateFromDirectory($buildWebDir, $zipPath)

$tamanhoMb = [math]::Round((Get-Item $zipPath).Length / 1MB, 2)
Write-Host ""
Write-Host "SUCESSO! Pacote pronto: $zipPath ($tamanhoMb MB)" -ForegroundColor Green
Write-Host "Proximo passo na HostGator (cPanel -> Gerenciador de Arquivos -> public_html/app):"
Write-Host "  1) Envie o arquivo hostgator-app-web.zip"
Write-Host "  2) Clique com o botao direito -> Extract (Extrair)"
Write-Host "  3) Apague o .zip depois de extrair e acesse https://app.seudominio.com.br"
