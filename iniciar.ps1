param([switch]$SemBuild)

$ErrorActionPreference = 'Stop'
$raiz = $PSScriptRoot
$front = Join-Path $raiz 'ui-frontend\src\main\react'
$env:JAVA_HOME = 'C:\Users\rafa\.jdks\openjdk-25.0.2'
$mvn = 'C:\Program Files\JetBrains\IntelliJ IDEA 2026.2.1\plugins\maven-plugin\lib\maven3\bin\mvn.cmd'

$arquivoToken = Join-Path $HOME '.cesbank-brapi-token'
if (-not $env:BRAPI_TOKEN -and (Test-Path $arquivoToken)) {
  $env:BRAPI_TOKEN = (Get-Content $arquivoToken -Raw).Trim()
}
Write-Host ("BRAPI_TOKEN: " + $(if ($env:BRAPI_TOKEN) { 'definido' } else { 'ausente (cotações de reserva)' }))

$catalogo = (Join-Path $raiz 'docs\operacoesbancarias\funcionalidades\F003-catalogo-demonstracao.csv') -replace '\\', '/'
$env:CESBANK_BOLETO_REGISTRO_ARQUIVO = "file:$catalogo"

Set-Location $raiz
if (-not $SemBuild) {
  Write-Host 'Compilando módulos (sem testes)...'
  & $mvn -o -q install -DskipTests -pl '!ui-frontend'
  if ($LASTEXITCODE -ne 0) { throw 'Falha na compilação do backend' }
}

if (-not (Test-Path (Join-Path $front 'node_modules'))) {
  Write-Host 'Instalando dependências do frontend...'
  Push-Location $front; npm install; Pop-Location
}

Start-Process powershell -ArgumentList '-NoExit', '-Command', "Set-Location '$front'; npm start"
Write-Host 'Frontend abrindo em outra janela (http://localhost:4200). Iniciando backend...'
& $mvn -o spring-boot:test-run -pl ui-backend
