# 远程库全量同步后巡检：MySQL 只读 + HTTP /auth/code 探测
param(
    [string]$RemoteHost = '172.16.17.102',
    [string]$RemotePwd = $env:RPM_REMOTE_MYSQL_PWD,
    [string]$MainDb = 'base_hk_project_v2',
    [string]$SlaveDb = 'rpm_research_project',
    [string]$BaseUrl = 'http://172.16.17.102:8080',
    [string]$MysqlBin = 'C:\mysql\bin',
    [switch]$Strict
)

if (-not $RemotePwd) { throw 'Set RPM_REMOTE_MYSQL_PWD before running.' }

$mysql = Join-Path $MysqlBin 'mysql.exe'
if (-not (Test-Path $mysql)) { $mysql = 'mysql' }

$failed = New-Object System.Collections.Generic.List[string]
function Add-Fail([string]$m) { $failed.Add($m); Write-Host "  FAIL: $m" -ForegroundColor Red }
function Add-Ok([string]$m) { Write-Host "  OK: $m" -ForegroundColor Green }

Write-Host "=== rpm_remote_post_sync_check ($RemoteHost) ===" -ForegroundColor Cyan

$env:MYSQL_PWD = $RemotePwd
$counts = & $mysql --host=$RemoteHost -uroot -N -e @"
SELECT 'main_tables',COUNT(*) FROM information_schema.tables WHERE table_schema='$MainDb'
UNION ALL SELECT 'slave_tables',COUNT(*) FROM information_schema.tables WHERE table_schema='$SlaveDb'
UNION ALL SELECT 'rpm_project',COUNT(*) FROM $SlaveDb.rpm_project
UNION ALL SELECT 'rpm_menus',COUNT(*) FROM $MainDb.sys_menu WHERE perms LIKE 'rpm:%'
UNION ALL SELECT 'flow_rpm_pub',COUNT(*) FROM $MainDb.flow_definition WHERE flow_code LIKE 'rpm_%' AND is_publish=1;
"@
foreach ($line in $counts) {
    if ($line -match '^main_tables\s+(\d+)$' -and [int]$Matches[1] -lt 50) { Add-Fail "main_tables=$($Matches[1])" }
    elseif ($line -match '^slave_tables\s+(\d+)$' -and [int]$Matches[1] -lt 25) { Add-Fail "slave_tables=$($Matches[1])" }
    elseif ($line -match '^rpm_project\s+(\d+)$' -and [int]$Matches[1] -lt 1) { Add-Fail "rpm_project=0" }
    else { Add-Ok $line }
}

try {
    $r = Invoke-WebRequest -Uri ($BaseUrl + '/auth/code') -UseBasicParsing -TimeoutSec 15
    if ($r.StatusCode -eq 200) { Add-Ok "GET /auth/code => 200" }
    else { Add-Fail "GET /auth/code => $($r.StatusCode)" }
} catch {
    Add-Fail "GET /auth/code => $($_.Exception.Message)"
    Write-Host "  hint: 确认远程 ruoyi-admin 已用 prod 配置重启，主库 URL=base_hk_project_v2，Redis 172.16.17.102:6379 可达" -ForegroundColor Yellow
}

if ($failed.Count -gt 0) {
    Write-Host "CHECK FAILED ($($failed.Count))" -ForegroundColor Red
    if ($Strict) { exit 1 }
    exit 2
}
Write-Host "CHECK OK" -ForegroundColor Green
exit 0
