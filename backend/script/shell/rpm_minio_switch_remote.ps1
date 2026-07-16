# MinIO 桶同步：本机 rpm -> 远端 cxzx-project-manage
# 依赖：Node.js + script/tools/minio-sync 下 npm install
param(
    [switch]$DryRun,
    [switch]$SkipDbPatch
)

$ErrorActionPreference = 'Stop'
$ScriptDir = Split-Path -Parent $PSScriptRoot
$SyncDir = Join-Path $ScriptDir 'tools\minio-sync'
$SqlPatch = Join-Path $ScriptDir 'sql\rpm_minio_remote_config_patch.sql'

Write-Host '== RPM MinIO 远端切换 ==' -ForegroundColor Cyan

if (-not (Test-Path (Join-Path $SyncDir 'node_modules'))) {
    Write-Host '[npm] installing @aws-sdk/client-s3 ...'
    Push-Location $SyncDir
    npm install --registry=https://registry.npmmirror.com 2>&1 | Out-Host
    Pop-Location
}

$syncArgs = @('sync-rpm-to-remote.mjs')
if ($DryRun) { $syncArgs += '--dry-run' }

Write-Host '[sync] local rpm -> remote cxzx-project-manage'
Push-Location $SyncDir
node @syncArgs
$syncExit = $LASTEXITCODE
Pop-Location
if ($syncExit -ne 0) { exit $syncExit }

if (-not $SkipDbPatch) {
    Write-Host '[db] applying rpm_minio_remote_config_patch.sql'
    cmd /c "mysql -uroot -p123456 ry_vue_5.x < `"$SqlPatch`""
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    Write-Host '[db] patch applied. Restart ruoyi-admin to refresh OSS cache.' -ForegroundColor Yellow
}

Write-Host '== Done ==' -ForegroundColor Green
