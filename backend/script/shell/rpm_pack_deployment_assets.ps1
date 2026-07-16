# 将 docs/ 与 script/ 打包为运维交付物（本仓库 .gitignore 已忽略这两目录，发版时手工交付）
param(
    [string]$ZipName = "rpm-deployment-assets.zip"
)

$moduleRoot = Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
$repoRoot = Split-Path $moduleRoot -Parent
$OutDir = Join-Path $repoRoot 'dist'
$docsDir = Join-Path $moduleRoot 'docs'
$scriptDir = Join-Path $moduleRoot 'script'

if (-not (Test-Path $docsDir)) { throw "docs not found: $docsDir" }
if (-not (Test-Path $scriptDir)) { throw "script not found: $scriptDir" }

New-Item -ItemType Directory -Force -Path $OutDir | Out-Null
$zipPath = Join-Path $OutDir $ZipName
if (Test-Path $zipPath) { Remove-Item -LiteralPath $zipPath -Force }

$staging = Join-Path $env:TEMP ("rpm-pack-" + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Force -Path $staging | Out-Null
try {
    Copy-Item -LiteralPath $docsDir -Destination (Join-Path $staging 'docs') -Recurse
    Copy-Item -LiteralPath $scriptDir -Destination (Join-Path $staging 'script') -Recurse
    Compress-Archive -Path (Join-Path $staging '*') -DestinationPath $zipPath -Force
    Write-Host "OK packed -> $zipPath"
} finally {
    Remove-Item -LiteralPath $staging -Recurse -Force -ErrorAction SilentlyContinue
}
