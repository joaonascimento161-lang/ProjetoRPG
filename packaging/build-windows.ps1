param(
    [string]$JdkHome = $env:JAVA_HOME,
    [string]$MakeNsis = 'makensis.exe'
)
$ErrorActionPreference = 'Stop'
if (-not $JdkHome) { throw 'Defina JAVA_HOME para o JDK 25 x64.' }
$Root = Split-Path -Parent $PSScriptRoot
Push-Location $Root
try {
    $Build = Join-Path $Root 'build'
    $Classes = Join-Path $Build 'classes'
    $Stage = Join-Path $Build 'stage'
    New-Item -ItemType Directory -Force $Classes, $Stage | Out-Null
    $Sources = @(Get-ChildItem -Path 'src' -Filter '*.java' -Recurse | ForEach-Object { $_.FullName })
    $Jar = Join-Path $Stage 'ProjetoRPG.jar'
    $Runtime = Join-Path $Stage 'runtime'
    & "$JdkHome\bin\javac.exe" -encoding UTF-8 -d $Classes @Sources
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao compilar.' }
    & "$JdkHome\bin\jar.exe" --create --file $Jar --main-class desktop.WindowsGame -C $Classes . -C resources .
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao empacotar o jogo.' }
    & "$JdkHome\bin\java.exe" -jar $Jar --self-test
    if ($LASTEXITCODE -ne 0) { throw 'Falha no teste do jogo.' }
    if (Test-Path $Runtime) { Remove-Item $Runtime -Recurse -Force }
    & "$JdkHome\bin\jlink.exe" --add-modules java.desktop --strip-debug --compress=zip-6 --no-header-files --no-man-pages --output $Runtime
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao criar o runtime.' }
    & $MakeNsis "/DSTAGE=$Stage" "/DOUTPUT=$Build\ProjetoRPG-Setup-x64.exe" 'packaging\ProjetoRPG.nsi'
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao gerar o instalador.' }
    Write-Host "Instalador: $Build\ProjetoRPG-Setup-x64.exe"
} finally { Pop-Location }
