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
    5) 可选 -Phase1RoleGate：在 quick selftest 上叠加阶段一角色门禁（-RoleSmoke 主库 B1~B4 + -RoleHttpSmoke 三账号接口；需后端明文登录配置与主库 smoke 用户种子）
    6) 可选 -DryRun：仅打印将执行的子步骤与关键参数，不调用 HTTP/MySQL，exit 0

  安全说明：
    - 所有 SQL 均为只读 SELECT/SHOW
    - MySQL 密码通过环境变量 RPM_MYSQL_PWD 传递，避免命令行明文

.EXAMPLE
  $env:RPM_MYSQL_PWD = '123456'
  .\rpm_p0_guard.ps1 -BaseUrl 'http://127.0.0.1:8080' -MysqlDb 'ry_vue_5.x' -SlaveDb 'rpm_research_project'

.EXAMPLE
  $env:RPM_MYSQL_PWD = '123456'
  .\rpm_p0_guard.ps1 -BaseUrl 'http://127.0.0.1:8080' -MysqlDb 'ry_vue_5.x' -SlaveDb 'rpm_research_project' -Phase1RoleGate

.EXAMPLE
  .\rpm_p0_guard.ps1 -BaseUrl 'http://127.0.0.1:8080' -MysqlDb 'ry_vue_5.x' -SlaveDb 'rpm_research_project' -DryRun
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
    [switch] $SkipMysql,
    [switch] $Phase1RoleGate,
    [switch] $DryRun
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

if ($DryRun.IsPresent) {
    Write-Step '[DryRun] Planned steps (no HTTP/MySQL subprocess will be executed)'
    if (-not $SkipHttp) {
        Write-Host "  - rpm_quick_selftest.ps1 -BaseUrl $BaseUrl -MysqlDb $MysqlDb -Strict (MysqlHost=$MysqlHost Port=$MysqlPort User=$MysqlUser)" -ForegroundColor Yellow
        if ($Phase1RoleGate.IsPresent) {
            Write-Host '    + flags: -RoleSmoke -RoleHttpSmoke (requires RPM_MYSQL_PWD; incompatible with -SkipMysql)' -ForegroundColor Yellow
        }
        if ($SkipMysql) {
            Write-Host '    + flag: -SkipMysql' -ForegroundColor Yellow
        }
    } else {
        Write-Host '  - Skip: quick selftest (-SkipHttp)' -ForegroundColor DarkGray
    }
    if (-not $SkipMysql) {
        Write-Host "  - mysql source rpm_inspection_main.sql on database $MysqlDb" -ForegroundColor Yellow
        Write-Host "  - mysql source _verify_rpm_patches.sql on database $MysqlDb" -ForegroundColor Yellow
        Write-Host "  - mysql source _health_check_slave.sql on database $SlaveDb" -ForegroundColor Yellow
        Write-Host '  - env: MYSQL_PWD from RPM_MYSQL_PWD for mysql CLI only' -ForegroundColor Yellow
    } else {
        Write-Host '  - Skip: MySQL blocks (-SkipMysql)' -ForegroundColor DarkGray
    }
    Write-Step 'DryRun done. exit 0.'
    exit 0
}

if (-not $SkipHttp) {
    Write-Step 'Run strict quick selftest'
    try {
        $ranQuickSelftest = $false
        if ($Phase1RoleGate.IsPresent -and $SkipMysql) {
            Add-Fail('-Phase1RoleGate requires MySQL (role SQL + HTTP smoke users); do not use with -SkipMysql')
        } elseif ($Phase1RoleGate.IsPresent -and [string]::IsNullOrWhiteSpace($env:RPM_MYSQL_PWD)) {
            Add-Fail('-Phase1RoleGate requires env RPM_MYSQL_PWD for -RoleSmoke')
        } elseif ($SkipMysql) {
            $ranQuickSelftest = $true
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
            $ranQuickSelftest = $true
            $selftestArgs = @{
                BaseUrl    = $BaseUrl
                Mysql      = $Mysql
                MysqlHost  = $MysqlHost
                MysqlPort  = $MysqlPort
                MysqlUser  = $MysqlUser
                MysqlDb    = $MysqlDb
                Strict     = $true
            }
            if ($Phase1RoleGate.IsPresent) {
                $selftestArgs['RoleSmoke'] = $true
                $selftestArgs['RoleHttpSmoke'] = $true
            }
            & (Join-Path $scriptRoot 'rpm_quick_selftest.ps1') @selftestArgs
        }
        if ($ranQuickSelftest) {
            if ($LASTEXITCODE -ne 0) {
                Add-Fail("rpm_quick_selftest strict failed with exit code $LASTEXITCODE")
            } else {
                Write-Host "  OK quick selftest strict pass" -ForegroundColor Green
            }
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
