<#
.SYNOPSIS
  RPM / 工作流联调便捷自检（本机）：探测后端可达性与关键流程发布状态。

.DESCRIPTION
  - 默认探测 GET /auth/code（与验收文档一致，无需登录）。
  - 可选：对主库查询 flow_definition 中 rpm_* 流程发布状态（只读）。
  - 通过 -Strict 启用门禁模式：任一关键检查失败即 exit 1。
  - 密码建议用环境变量 RPM_MYSQL_PWD 传入，避免出现在命令行历史。
  - 登录后的接口串行探测见同目录 rpm_api_serial_acceptance.ps1（需 dev 关闭 api 加解密与验证码后重启后端）。
  - -RoleSmoke：额外执行 script/sql/rpm_inspection_phase1_role_smoke.sql（阶段一 B1~B4 菜单/权限门禁，需 RPM_MYSQL_PWD）。
  - -MainInspection：额外执行 script/sql/rpm_inspection_main.sql，并读取 gate_* 行（PASS/FAIL）。
  - -RoleHttpSmoke：三科研测试账号 HTTP 探测（待办 list=200；全部待办 monitor 专员/负责人=403、管理员=200），需后端明文登录；账号见 script/sql/rpm_phase1_smoke_test_users_seed.sql。

.EXAMPLE
  .\rpm_quick_selftest.ps1

.EXAMPLE
  $env:RPM_MYSQL_PWD = '123456'; .\rpm_quick_selftest.ps1 -BaseUrl 'http://127.0.0.1:8080' -MysqlDb 'ry_vue_5.x' -Strict -RoleSmoke -RoleHttpSmoke
#>
param(
    [string] $BaseUrl = 'http://127.0.0.1:8080',
    [switch] $SkipHttp,
    [string] $Mysql = 'mysql',
    [string] $MysqlHost = '127.0.0.1',
    [int] $MysqlPort = 3306,
    [string] $MysqlUser = 'root',
    [string] $MysqlDb = 'ry_vue_5.x',
    [switch] $SkipMysql,
    [switch] $Strict,
    [switch] $RoleSmoke,
    [switch] $RoleHttpSmoke,
    [switch] $MainInspection
)

$ErrorActionPreference = 'Stop'
$failedChecks = New-Object System.Collections.Generic.List[string]
$warnChecks = New-Object System.Collections.Generic.List[string]
$httpSelftestOk = $false

function Write-Step($msg) {
    Write-Host "[rpm_selftest] $msg" -ForegroundColor Cyan
}

function Add-Warn([string] $msg) {
    $warnChecks.Add($msg)
    Write-Host "  WARN: $msg" -ForegroundColor Yellow
}

function Add-Fail([string] $msg) {
    $failedChecks.Add($msg)
    Write-Host "  FAIL: $msg" -ForegroundColor Red
}

if (-not $SkipHttp) {
    Write-Step "HTTP: $BaseUrl/auth/code"
    try {
        $resp = Invoke-WebRequest -Uri "$BaseUrl/auth/code" -UseBasicParsing -TimeoutSec 8
        if ($resp.StatusCode -eq 200) {
            Write-Host "  OK status=$($resp.StatusCode)" -ForegroundColor Green
            $httpSelftestOk = $true
        } else {
            Add-Fail("GET /auth/code returned status=$($resp.StatusCode)")
        }
    } catch {
        Add-Fail("GET /auth/code failed: $($_.Exception.Message)")
        Write-Host '  hint: start ruoyi-admin first; port often 8080 (see application.yml / application-dev.yml)' -ForegroundColor DarkGray
    }
} else {
    Write-Step "Skip HTTP (-SkipHttp)"
}

if (-not $SkipMysql) {
    $pwd = $env:RPM_MYSQL_PWD
    if ([string]::IsNullOrEmpty($pwd)) {
        Add-Warn('Skip MySQL: set env RPM_MYSQL_PWD to check flow_definition publish state')
    } else {
        Write-Step "MySQL read-only: $MysqlHost`:$MysqlPort / $MysqlDb"
        $env:MYSQL_PWD = $pwd
        $sql = "SELECT flow_code, version, is_publish FROM flow_definition WHERE flow_code LIKE 'rpm_%' AND IFNULL(del_flag,'0')='0' ORDER BY flow_code;"
        try {
            $rows = & $Mysql -h $MysqlHost -P $MysqlPort -u $MysqlUser --default-character-set=utf8mb4 ("--database=$MysqlDb") --batch --skip-column-names -e $sql 2>&1
            if ($LASTEXITCODE -ne 0) {
                Add-Fail("mysql command failed with exit code $LASTEXITCODE")
                if ($rows) {
                    Write-Host $rows
                }
            } else {
                if (-not $rows -or $rows.Count -eq 0) {
                    Add-Fail('no rpm_* flow definitions found in flow_definition')
                } else {
                    $tableRows = @()
                    foreach ($line in $rows) {
                        if ([string]::IsNullOrWhiteSpace("$line")) { continue }
                        $parts = "$line".Split("`t")
                        if ($parts.Count -lt 3) { continue }
                        $tableRows += [PSCustomObject]@{
                            flow_code  = $parts[0]
                            version    = $parts[1]
                            is_publish = $parts[2]
                        }
                    }
                    if ($tableRows.Count -eq 0) {
                        Add-Fail('unable to parse rpm flow_definition rows')
                    } else {
                        Write-Host '  flow_definition snapshot:' -ForegroundColor Green
                        $tableRows | Format-Table -AutoSize
                        $notPublished = $tableRows | Where-Object { "$($_.is_publish)" -ne '1' }
                        if ($notPublished.Count -gt 0) {
                            $codes = ($notPublished | ForEach-Object { $_.flow_code }) -join ', '
                            Add-Fail("flow not published (is_publish!=1): $codes")
                        } else {
                            Write-Host '  OK all rpm_* flows are published (is_publish=1)' -ForegroundColor Green
                        }
                    }
                }
            }
        } catch {
            Add-Fail("mysql query execution failed: $($_.Exception.Message)")
        } finally {
            Remove-Item Env:\MYSQL_PWD -ErrorAction SilentlyContinue
        }
    }
} else {
    Write-Step "Skip MySQL (-SkipMysql)"
}

if ($RoleSmoke.IsPresent) {
    if ($SkipMysql) {
        Add-Warn('Skip role smoke (-RoleSmoke) because -SkipMysql is set')
    } elseif ([string]::IsNullOrEmpty($env:RPM_MYSQL_PWD)) {
        Add-Warn('Skip role smoke (-RoleSmoke): set env RPM_MYSQL_PWD')
    } else {
        $insFile = Join-Path $PSScriptRoot '..\sql\rpm_inspection_phase1_role_smoke.sql'
        if (-not (Test-Path -LiteralPath $insFile)) {
            Add-Fail("role smoke SQL not found: $insFile")
        } else {
            Write-Step "MySQL role smoke (phase1 B1-B4): $MysqlHost`:$MysqlPort / $MysqlDb"
            $env:MYSQL_PWD = $env:RPM_MYSQL_PWD
            try {
                $raw = Get-Content -LiteralPath $insFile -Raw -Encoding UTF8 | & $Mysql -h $MysqlHost -P $MysqlPort -u $MysqlUser --default-character-set=utf8mb4 ("--database=$MysqlDb") --batch --skip-column-names 2>&1
                if ($LASTEXITCODE -ne 0) {
                    Add-Fail("role smoke mysql exit code: $LASTEXITCODE")
                    if ($raw) { Write-Host $raw }
                } else {
                    $lines = @()
                    if ($null -ne $raw) {
                        if ($raw -is [System.Array]) { $lines = $raw } else { $lines = "$raw" -split "`r?`n" }
                    }
                    Write-Host '  role_smoke results:' -ForegroundColor Green
                    foreach ($line in $lines) {
                        $t = "$line".Trim()
                        if ([string]::IsNullOrWhiteSpace($t)) { continue }
                        $parts = $t -split "`t", 2, 'SimpleMatch'
                        if ($parts.Count -lt 2) { continue }
                        $chk = $parts[0]
                        $st = $parts[1]
                        Write-Host "    $chk -> $st"
                        if ($st -ne 'PASS') {
                            Add-Fail("role_smoke $chk returned $st")
                        }
                    }
                }
            } catch {
                Add-Fail("role smoke query failed: $($_.Exception.Message)")
            } finally {
                Remove-Item Env:\MYSQL_PWD -ErrorAction SilentlyContinue
            }
        }
    }
}

if ($MainInspection.IsPresent) {
    if ($SkipMysql) {
        Add-Warn('Skip main inspection (-MainInspection) because -SkipMysql is set')
    } elseif ([string]::IsNullOrEmpty($env:RPM_MYSQL_PWD)) {
        Add-Warn('Skip main inspection (-MainInspection): set env RPM_MYSQL_PWD')
    } else {
        $insMainFile = Join-Path $PSScriptRoot '..\sql\rpm_inspection_main.sql'
        if (-not (Test-Path -LiteralPath $insMainFile)) {
            Add-Fail("main inspection SQL not found: $insMainFile")
        } else {
            Write-Step "MySQL main inspection: $MysqlHost`:$MysqlPort / $MysqlDb"
            $env:MYSQL_PWD = $env:RPM_MYSQL_PWD
            try {
                $raw = Get-Content -LiteralPath $insMainFile -Raw -Encoding UTF8 | & $Mysql -h $MysqlHost -P $MysqlPort -u $MysqlUser --default-character-set=utf8mb4 ("--database=$MysqlDb") --batch --skip-column-names 2>&1
                if ($LASTEXITCODE -ne 0) {
                    Add-Fail("main inspection mysql exit code: $LASTEXITCODE")
                    if ($raw) { Write-Host $raw }
                } else {
                    $lines = @()
                    if ($null -ne $raw) {
                        if ($raw -is [System.Array]) { $lines = $raw } else { $lines = "$raw" -split "`r?`n" }
                    }
                    Write-Host '  main_inspection gates:' -ForegroundColor Green
                    foreach ($line in $lines) {
                        $t = "$line".Trim()
                        if ([string]::IsNullOrWhiteSpace($t)) { continue }
                        if (-not $t.StartsWith('gate_')) { continue }
                        $parts = $t -split "`t"
                        if ($parts.Count -lt 2) { continue }
                        $chk = $parts[0]
                        $st = $parts[1]
                        $detail = if ($parts.Count -ge 3) { $parts[2] } else { '' }
                        Write-Host "    $chk -> $st $detail"
                        if ($st -ne 'PASS') {
                            Add-Fail("main_inspection $chk returned $st")
                        }
                    }
                }
            } catch {
                Add-Fail("main inspection query failed: $($_.Exception.Message)")
            } finally {
                Remove-Item Env:\MYSQL_PWD -ErrorAction SilentlyContinue
            }
        }
    }
}

if ($RoleHttpSmoke.IsPresent) {
    if ($SkipHttp) {
        Add-Warn('Skip role HTTP smoke (-RoleHttpSmoke) because -SkipHttp is set')
    } elseif (-not $httpSelftestOk) {
        Add-Warn('Skip role HTTP smoke (-RoleHttpSmoke): GET /auth/code did not succeed')
    } else {
        $httpScript = Join-Path $PSScriptRoot 'rpm_phase1_role_http_smoke.ps1'
        if (-not (Test-Path -LiteralPath $httpScript)) {
            Add-Fail("role HTTP smoke script not found: $httpScript")
        } else {
            Write-Step "HTTP role smoke (phase1): $BaseUrl"
            try {
                & $httpScript -BaseUrl $BaseUrl
                if ($LASTEXITCODE -ne 0) {
                    Add-Fail("role HTTP smoke script exit code $LASTEXITCODE")
                }
            } catch {
                Add-Fail("role HTTP smoke invocation failed: $($_.Exception.Message)")
            }
        }
    }
}

Write-Step "Summary: failed=$($failedChecks.Count), warnings=$($warnChecks.Count), strict=$($Strict.IsPresent)"
if ($failedChecks.Count -gt 0) {
    Write-Host '[rpm_selftest] failed checks:' -ForegroundColor Red
    foreach ($f in $failedChecks) { Write-Host "  - $f" -ForegroundColor Red }
}
if ($warnChecks.Count -gt 0) {
    Write-Host '[rpm_selftest] warnings:' -ForegroundColor Yellow
    foreach ($w in $warnChecks) { Write-Host "  - $w" -ForegroundColor Yellow }
}

if ($Strict -and ($failedChecks.Count -gt 0 -or $warnChecks.Count -gt 0)) {
    Write-Step 'Done. exit 1 (strict gate failed).'
    exit 1
}
if ($failedChecks.Count -gt 0) {
    Write-Step 'Done. exit 2 (check failures detected).'
    exit 2
}
Write-Step 'Done. exit 0.'
exit 0
