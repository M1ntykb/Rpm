# 代为执行：远程库兼容修复 + 本机代理后端联调验收（远程 8080 为 Nacos，非 ruoyi-admin）
param(
    [string]$RemoteHost = '172.16.17.102',
    [string]$RemotePwd = $env:RPM_REMOTE_MYSQL_PWD,
    [switch]$SkipCompatFix,
    [switch]$SkipAcceptance,
    [switch]$SkipE2e
)

$ErrorActionPreference = 'Stop'
$scriptRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
# 安全整改（2026-08-04）：移除硬编码远程库密码，必须经环境变量注入
if (-not $RemotePwd) { throw '请先设置环境变量 RPM_REMOTE_MYSQL_PWD（旧硬编码密码已移除）' }
$env:RPM_REMOTE_MYSQL_PWD = $RemotePwd
$env:RPM_MYSQL_PWD = $RemotePwd

Write-Host '=== rpm_remote_execute ===' -ForegroundColor Cyan

if (-not $SkipCompatFix) {
    & (Join-Path $scriptRoot 'rpm_remote_db_compat_fix.ps1') -RemoteHost $RemoteHost -RemotePwd $RemotePwd
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}

$localUp = $false
try {
    $r = Invoke-WebRequest -Uri 'http://127.0.0.1:8080/auth/code' -UseBasicParsing -TimeoutSec 5
    $localUp = ($r.StatusCode -eq 200)
} catch { $localUp = $false }

if (-not $localUp) {
    Write-Host 'Starting local ruoyi-admin -> remote DB (background)...' -ForegroundColor Yellow
    Start-Process -FilePath 'powershell.exe' -ArgumentList @(
        '-NoProfile', '-ExecutionPolicy', 'Bypass',
        '-File', (Join-Path $scriptRoot 'rpm_start_admin_remote_db.ps1')
    ) -WindowStyle Hidden
    $deadline = (Get-Date).AddMinutes(3)
    do {
        Start-Sleep -Seconds 5
        try {
            $r = Invoke-WebRequest -Uri 'http://127.0.0.1:8080/auth/code' -UseBasicParsing -TimeoutSec 5
            $localUp = ($r.StatusCode -eq 200)
        } catch { $localUp = $false }
    } while (-not $localUp -and (Get-Date) -lt $deadline)
    if (-not $localUp) { throw 'local proxy backend did not become ready on :8080' }
}

if (-not $SkipAcceptance) {
    & (Join-Path $scriptRoot 'rpm_integration_acceptance.ps1') `
        -BaseUrl 'http://127.0.0.1:8080' `
        -MysqlHost $RemoteHost `
        -MysqlDb 'base_hk_project_v2' `
        -SlaveDb 'rpm_research_project' `
        -SkipE2e:$SkipE2e
    exit $LASTEXITCODE
}

Write-Host 'REMOTE EXECUTE OK (DB compat + optional acceptance)' -ForegroundColor Green
exit 0
