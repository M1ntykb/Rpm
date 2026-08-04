# RPM Docker 预检：本机 vs 内网 MySQL/Redis 同步对比
#
# 用法：
#   $env:RPM_MYSQL_PWD='123456'
#   $env:RPM_REMOTE_MYSQL_PWD='Hky*2103'
#   .\script\shell\rpm_docker_preflight_db_sync.ps1
#   .\script\shell\rpm_docker_preflight_db_sync.ps1 -Strict
#
# Docker 实装默认映射（2026-07-14 对比结论）：
#   master -> 172.16.17.102 / base_hk_project_v2
#   slave  -> 172.16.17.102 / rpm_research_project
#   本机开发常用 master=ry_vue_5.x（与远端 base_hk 表结构同构、数据接近）

param(
    [string]$LocalHost = '127.0.0.1',
    [string]$RemoteHost = '172.16.17.102',
    [string]$LocalMasterDb = 'ry_vue_5.x',
    [string]$RemoteMasterDb = 'base_hk_project_v2',
    [string]$SlaveDb = 'rpm_research_project',
    [string]$MysqlExe = '',
    [switch]$Strict,
    [string]$ReportPath = ''
)

$ErrorActionPreference = 'Continue'
$localPwd = if ($env:RPM_MYSQL_PWD) { $env:RPM_MYSQL_PWD } else { '123456' }
# 安全整改（2026-08-04）：移除硬编码远程库密码，必须经环境变量注入
if (-not $env:RPM_REMOTE_MYSQL_PWD) { throw '请先设置环境变量 RPM_REMOTE_MYSQL_PWD（旧硬编码密码已移除）' }
$remotePwd = $env:RPM_REMOTE_MYSQL_PWD

if (-not $MysqlExe) {
    foreach ($c in @(
        (Get-Command mysql -ErrorAction SilentlyContinue | Select-Object -ExpandProperty Source),
        'F:\Code\mysql\bin\mysql.exe',
        'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe'
    )) {
        if ($c -and (Test-Path $c)) { $MysqlExe = $c; break }
    }
}
if (-not $MysqlExe) { throw 'mysql client not found; set -MysqlExe' }

function Invoke-Q([string]$DbHost, [string]$Pwd, [string]$Sql) {
    & $MysqlExe -h $DbHost -P 3306 -uroot "-p$Pwd" -N -B -e $Sql 2>$null
}

function Test-Tcp([string]$Computer, [int]$Port) {
    $t = Test-NetConnection -ComputerName $Computer -Port $Port -WarningAction SilentlyContinue
    return [bool]$t.TcpTestSucceeded
}

$lines = New-Object System.Collections.Generic.List[string]
function Log([string]$msg) {
    Write-Host $msg
    [void]$lines.Add($msg)
}

Log "# Docker Preflight DB Sync Report ($(Get-Date -Format 'yyyy-MM-dd HH:mm:ss'))"
Log ""
Log "## Connectivity"
$tcpL = Test-Tcp $LocalHost 3306
$tcpR = Test-Tcp $RemoteHost 3306
$tcpRedis = Test-Tcp $RemoteHost 6379
Log "- local MySQL ${LocalHost}:3306 = $tcpL"
Log "- remote MySQL ${RemoteHost}:3306 = $tcpR"
Log "- remote Redis ${RemoteHost}:6379 = $tcpRedis"

if (-not $tcpL -or -not $tcpR) {
    Log ""
    Log "**BLOCK**: MySQL TCP failed"
    if ($Strict) { exit 1 }
    exit 2
}

Log ""
Log "## Master/Slave mapping (conclusion)"
Log "- **Docker/remote master**: ``$RemoteMasterDb`` @ $RemoteHost"
Log "- **Docker/remote slave**: ``$SlaveDb`` @ $RemoteHost"
Log "- **Local dev master (application-dev.yml)**: ``$LocalMasterDb`` @ $LocalHost"
Log "- Local also has ``base_hk_project_v2`` (thinner copy; not the active local master)"
Log "- Remote also has ``ry_vue_5.x`` with same table set as ``base_hk_project_v2`` (parallel copy)"

function Get-Tables([string]$H, [string]$P, [string]$Db) {
    @(Invoke-Q $H $P "SELECT TABLE_NAME FROM information_schema.TABLES WHERE TABLE_SCHEMA='$Db' AND TABLE_TYPE='BASE TABLE' ORDER BY TABLE_NAME;")
}

$blockers = New-Object System.Collections.Generic.List[string]

Log ""
Log "## Schema: master ``$LocalMasterDb`` (local) vs ``$RemoteMasterDb`` (remote)"
$lt = Get-Tables $LocalHost $localPwd $LocalMasterDb
$rt = Get-Tables $RemoteHost $remotePwd $RemoteMasterDb
Log "- table count local=$($lt.Count) remote=$($rt.Count)"
$onlyL = @(Compare-Object $lt $rt | Where-Object SideIndicator -eq '<=' | ForEach-Object InputObject)
$onlyR = @(Compare-Object $lt $rt | Where-Object SideIndicator -eq '=>' | ForEach-Object InputObject)
Log "- only_local=$($onlyL.Count) only_remote=$($onlyR.Count)"
if ($onlyL.Count) { Log ("  only_local: " + ($onlyL -join ', ')) }
if ($onlyR.Count) {
    Log ("  only_remote: " + ($onlyR -join ', '))
    [void]$blockers.Add("master missing on remote: $($onlyR -join ',')")
}

Log ""
Log "## Schema: slave ``$SlaveDb``"
$lt2 = Get-Tables $LocalHost $localPwd $SlaveDb
$rt2 = Get-Tables $RemoteHost $remotePwd $SlaveDb
Log "- table count local=$($lt2.Count) remote=$($rt2.Count)"
$onlyL2 = @(Compare-Object $lt2 $rt2 | Where-Object SideIndicator -eq '<=' | ForEach-Object InputObject)
$onlyR2 = @(Compare-Object $lt2 $rt2 | Where-Object SideIndicator -eq '=>' | ForEach-Object InputObject)
Log "- only_local=$($onlyL2.Count) only_remote=$($onlyR2.Count)"
if ($onlyL2.Count) { Log ("  only_local: " + ($onlyL2 -join ', ')) }
if ($onlyR2.Count) {
    Log ("  only_remote: " + ($onlyR2 -join ', '))
    [void]$blockers.Add("slave missing on remote: $($onlyR2 -join ',')")
}
if (($onlyL2 -contains 'rpm_apply_form_parse_task') -and -not ($rt2 -contains 'rpm_apply_form_parse_task')) {
    [void]$blockers.Add('remote slave missing rpm_apply_form_parse_task (async OCR)')
}

Log ""
Log "## Key row counts"
$masterKeys = @('sys_user','sys_menu','sys_role','sys_oss','flow_definition')
foreach ($t in $masterKeys) {
    $lc = Invoke-Q $LocalHost $localPwd "SELECT COUNT(*) FROM ``$LocalMasterDb``.$t;"
    $rc = Invoke-Q $RemoteHost $remotePwd "SELECT COUNT(*) FROM ``$RemoteMasterDb``.$t;"
    Log "- MASTER $t local=$lc remote=$rc"
}
$slaveKeys = @('rpm_project','rpm_project_member','rpm_project_file','rpm_apply_form_parse_task','rpm_project_milestone')
foreach ($t in $slaveKeys) {
    $lc = Invoke-Q $LocalHost $localPwd "SELECT COUNT(*) FROM ``$SlaveDb``.$t;"
    $rc = Invoke-Q $RemoteHost $remotePwd "SELECT COUNT(*) FROM ``$SlaveDb``.$t;"
    Log "- SLAVE $t local=$lc remote=$rc"
}

Log ""
Log "## Verdict"
if (-not $tcpRedis) { Log "- WARN: Redis TCP failed (login/session may fail)" }
if ($blockers.Count -eq 0) {
    Log "- OK: no structural blockers for Docker pointing at remote master/slave"
} else {
    Log "- BLOCKERS:"
    foreach ($b in $blockers) { Log "  - $b" }
}

if (-not $ReportPath) {
    $ReportPath = Join-Path $PSScriptRoot '..\..\docs\_docker_preflight_report.md'
    $ReportPath = [System.IO.Path]::GetFullPath($ReportPath)
}
$dir = Split-Path $ReportPath -Parent
if (-not (Test-Path $dir)) { New-Item -ItemType Directory -Force -Path $dir | Out-Null }
$lines -join "`n" | Set-Content -Path $ReportPath -Encoding UTF8
Log ""
Log "Report written: $ReportPath"

if ($Strict -and $blockers.Count -gt 0) { exit 1 }
exit 0
