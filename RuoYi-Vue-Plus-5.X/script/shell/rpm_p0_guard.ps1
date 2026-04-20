<#
.SYNOPSIS
  RPM 生命周期 P0 一键门禁（本机）：串联自检 + SQL 巡检，任一失败退出非 0。

.DESCRIPTION
  目标：把分散的 P0 检查收敛为一条可执行命令，供值班/联调/CI 复用。
  检查内容：
    1) HTTP /auth/code 可达
    2) flow_definition 中 rpm_* 流程发布状态（is_publish=1）
    3) 主库 SQL 巡检（rpm_inspection_main.sql、_verify_rpm_patches.sql）
    4) 从库健康检查（_health_check_slave.sql）

  安全说明：
    - 所有 SQL 均为只读 SELECT/SHOW
    - MySQL 密码通过环境变量 RPM_MYSQL_PWD 传递，避免命令行明文

.EXAMPLE
  $env:RPM_MYSQL_PWD = '123456'
  .\rpm_p0_guard.ps1 -BaseUrl 'http://127.0.0.1:8080' -MysqlDb 'ry_vue_5.x' -SlaveDb 'rpm_research_project'
#>
[CmdletBinding()]
param(
    [string] $BaseUrl = 'http://127.0.0.1:8080',
    [string] $Mysql = 'mysql',
    [string] $MysqlHost = '127.0.0.1',
    [int] $MysqlPort = 3306,
    [string] $MysqlUser = 'root',
    [string] $MysqlDb = 'ry_vue_5.x',
    [string] $SlaveDb = 'rpm_research_project',
    [switch] $SkipHttp,
    [switch] $SkipMysql
)

$ErrorActionPreference = 'Stop'
$failedSteps = New-Object System.Collections.Generic.List[string]
$scriptRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$repoRoot = Resolve-Path (Join-Path $scriptRoot '..\..')
$sqlDir = Join-Path $repoRoot 'script\sql'

function Write-Step([string] $msg) {
    Write-Host "[rpm_p0_guard] $msg" -ForegroundColor Cyan
}

function Add-Fail([string] $msg) {
    $failedSteps.Add($msg)
    Write-Host "  FAIL: $msg" -ForegroundColor Red
}

function Require-Path([string] $path) {
    if (-not (Test-Path $path)) {
        throw "file not found: $path"
    }
}

function Invoke-MysqlSqlFile(
    [string] $DbName,
    [string] $SqlPath,
    [string] $StepName
) {
    Write-Step "$StepName ($DbName): $SqlPath"
    try {
        $result = & $Mysql -h $MysqlHost -P $MysqlPort -u $MysqlUser --default-character-set=utf8mb4 ("--database=$DbName") -e ("source " + $SqlPath) 2>&1
        if ($LASTEXITCODE -ne 0) {
            Add-Fail("$StepName failed with mysql exit code $LASTEXITCODE")
            if ($result) { Write-Host $result }
            return
        }
        Write-Host "  OK" -ForegroundColor Green
        if ($result) { Write-Host $result }
    } catch {
        Add-Fail("$StepName exception: $($_.Exception.Message)")
    }
}

try {
    Require-Path (Join-Path $scriptRoot 'rpm_quick_selftest.ps1')
    Require-Path (Join-Path $sqlDir 'rpm_inspection_main.sql')
    Require-Path (Join-Path $sqlDir '_verify_rpm_patches.sql')
    Require-Path (Join-Path $sqlDir '_health_check_slave.sql')
} catch {
    Add-Fail($_.Exception.Message)
    Write-Step "Done. exit 1."
    exit 1
}

if (-not $SkipHttp) {
    Write-Step 'Run strict quick selftest'
    try {
        if ($SkipMysql) {
            & (Join-Path $scriptRoot 'rpm_quick_selftest.ps1') `
                -BaseUrl $BaseUrl `
                -Mysql $Mysql `
                -MysqlHost $MysqlHost `
                -MysqlPort $MysqlPort `
                -MysqlUser $MysqlUser `
                -MysqlDb $MysqlDb `
                -Strict `
                -SkipMysql
        } else {
            & (Join-Path $scriptRoot 'rpm_quick_selftest.ps1') `
                -BaseUrl $BaseUrl `
                -Mysql $Mysql `
                -MysqlHost $MysqlHost `
                -MysqlPort $MysqlPort `
                -MysqlUser $MysqlUser `
                -MysqlDb $MysqlDb `
                -Strict
        }
        if ($LASTEXITCODE -ne 0) {
            Add-Fail("rpm_quick_selftest strict failed with exit code $LASTEXITCODE")
        } else {
            Write-Host "  OK quick selftest strict pass" -ForegroundColor Green
        }
    } catch {
        Add-Fail("rpm_quick_selftest execution failed: $($_.Exception.Message)")
    }
} else {
    Write-Step 'Skip HTTP + quick selftest (-SkipHttp)'
}

if (-not $SkipMysql) {
    if ([string]::IsNullOrWhiteSpace($env:RPM_MYSQL_PWD)) {
        Add-Fail('RPM_MYSQL_PWD is empty; mysql checks cannot run')
    } else {
        $env:MYSQL_PWD = $env:RPM_MYSQL_PWD
        try {
            Invoke-MysqlSqlFile -DbName $MysqlDb -SqlPath (Join-Path $sqlDir 'rpm_inspection_main.sql') -StepName 'Main DB inspection'
            Invoke-MysqlSqlFile -DbName $MysqlDb -SqlPath (Join-Path $sqlDir '_verify_rpm_patches.sql') -StepName 'Main DB patch verify'
            Invoke-MysqlSqlFile -DbName $SlaveDb -SqlPath (Join-Path $sqlDir '_health_check_slave.sql') -StepName 'Slave DB health check'
        } finally {
            Remove-Item Env:\MYSQL_PWD -ErrorAction SilentlyContinue
        }
    }
} else {
    Write-Step 'Skip MySQL checks (-SkipMysql)'
}

Write-Step "Summary: failed=$($failedSteps.Count)"
if ($failedSteps.Count -gt 0) {
    Write-Host '[rpm_p0_guard] failed steps:' -ForegroundColor Red
    foreach ($s in $failedSteps) {
        Write-Host "  - $s" -ForegroundColor Red
    }
    Write-Step 'Done. exit 1.'
    exit 1
}

Write-Step 'Done. exit 0.'
exit 0
