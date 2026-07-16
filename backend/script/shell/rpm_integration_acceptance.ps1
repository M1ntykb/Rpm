<#
.SYNOPSIS
  RPM 联调验收一键编排（本机）：P0 门禁 + 串行 API + 阶段二 E2E + 在研冒烟 + 生命周期只读。

.DESCRIPTION
  串联近期 Epic（TIME / MSG / BUDVER）合入后的自动化验收项，避免手工逐条执行遗漏参数。
  默认在研项目 490003；只读冒烟对 490003 / 490002 / 490001 分别传 -ProjectId。

.EXAMPLE
  $env:RPM_MYSQL_PWD = '123456'
  .\script\shell\rpm_integration_acceptance.ps1

.EXAMPLE
  .\script\shell\rpm_integration_acceptance.ps1 -DryRun

.EXAMPLE
  .\script\shell\rpm_integration_acceptance.ps1 -IncludeBuild

.EXAMPLE
  $env:RPM_MYSQL_PWD = '123456'
  .\script\shell\rpm_integration_acceptance.ps1 -IncludeMinio
#>
[CmdletBinding()]
param(
    [string] $BaseUrl = 'http://127.0.0.1:8080',
    [string] $MysqlHost = '127.0.0.1',
    [string] $MysqlDb = 'ry_vue_5.x',
    [string] $SlaveDb = 'rpm_research_project',
    [long] $InProgressProjectId = 490003,
    [long[]] $ReadonlyProjectIds = @(490003, 490002, 490001),
    [switch] $SkipP0Guard,
    [switch] $SkipE2e,
    [switch] $SkipInProgressSmoke,
    [switch] $SkipReadonlySmoke,
    [switch] $SkipMtwfValidation,
    [switch] $IncludeBuild,
    [switch] $IncludeMinio,
    [switch] $DryRun
)

$ErrorActionPreference = 'Stop'
$scriptRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$failedSteps = New-Object System.Collections.Generic.List[string]
$passedSteps = New-Object System.Collections.Generic.List[string]

function Write-Banner([string] $msg) {
    Write-Host "`n========== $msg ==========" -ForegroundColor Cyan
}

function Invoke-Step([string] $name, [scriptblock] $action) {
    Write-Banner $name
    if ($DryRun) {
        Write-Host "[dry-run] skip execution" -ForegroundColor DarkGray
        $passedSteps.Add("$name (dry-run)")
        return
    }
    try {
        & $action
        if ($LASTEXITCODE -ne 0) {
            $failedSteps.Add("$name exit=$LASTEXITCODE")
            return
        }
        $passedSteps.Add($name)
    } catch {
        $failedSteps.Add("$name exception: $($_.Exception.Message)")
    }
}

Write-Host '[rpm_integration_acceptance] start' -ForegroundColor Green
Write-Host "  BaseUrl=$BaseUrl InProgressProjectId=$InProgressProjectId ReadonlyProjectIds=$($ReadonlyProjectIds -join ',') IncludeMinio=$($IncludeMinio.IsPresent)" -ForegroundColor Gray

if ($IncludeMinio) {
    Invoke-Step 'rpm_minio_oss_acceptance.ps1 -Strict' {
        & (Join-Path $scriptRoot 'rpm_minio_oss_acceptance.ps1') -BaseUrl $BaseUrl -Strict
    }
    Invoke-Step 'rpm_attachment_minio_smoke.ps1 -Strict' {
        & (Join-Path $scriptRoot 'rpm_attachment_minio_smoke.ps1') -BaseUrl $BaseUrl -Strict
    }
}

if (-not $SkipP0Guard) {
    Invoke-Step 'rpm_p0_guard.ps1' {
        & (Join-Path $scriptRoot 'rpm_p0_guard.ps1') -BaseUrl $BaseUrl -MysqlHost $MysqlHost -MysqlDb $MysqlDb -SlaveDb $SlaveDb
    }
}

if (-not $SkipMtwfValidation) {
    Invoke-Step 'rpm_mtwf_tenant_flow_smoke.ps1' {
        & (Join-Path $scriptRoot 'rpm_mtwf_tenant_flow_smoke.ps1') -BaseUrl $BaseUrl -MysqlHost $MysqlHost -MysqlDb $MysqlDb
    }
}

Invoke-Step 'rpm_api_serial_acceptance.ps1 -QuickMode' {
    & (Join-Path $scriptRoot 'rpm_api_serial_acceptance.ps1') -BaseUrl $BaseUrl -QuickMode
}

Invoke-Step 'rpm_api_serial_acceptance.ps1 full' {
    & (Join-Path $scriptRoot 'rpm_api_serial_acceptance.ps1') -BaseUrl $BaseUrl
}

if (-not $SkipE2e) {
    Invoke-Step 'rpm_phase2_e2e_submit_http.ps1' {
        & (Join-Path $scriptRoot 'rpm_phase2_e2e_submit_http.ps1') -BaseUrl $BaseUrl -ProjectId $InProgressProjectId
    }
    Invoke-Step 'rpm_phase2_e2e_workflow_http.ps1' {
        & (Join-Path $scriptRoot 'rpm_phase2_e2e_workflow_http.ps1') -BaseUrl $BaseUrl -ProjectId $InProgressProjectId
    }
    Invoke-Step 'rpm_phase2_e2e_change_workflow_http.ps1' {
        & (Join-Path $scriptRoot 'rpm_phase2_e2e_change_workflow_http.ps1') -BaseUrl $BaseUrl -ProjectId $InProgressProjectId
    }
}

if (-not $SkipInProgressSmoke) {
    Invoke-Step 'rpm_inprogress_module_smoke.ps1 full' {
        & (Join-Path $scriptRoot 'rpm_inprogress_module_smoke.ps1') `
            -BaseUrl $BaseUrl `
            -ProjectId $InProgressProjectId `
            -IncludeBudgetItemCrud `
            -IncludeBudgetExecutionValidation `
            -IncludeInProgressValidation `
            -IncludeMessageValidation `
            -IncludeBudgetVersionValidation `
            -IncludeBudgetHrSyncValidation
    }
}

if (-not $SkipReadonlySmoke) {
    foreach ($roProjectId in $ReadonlyProjectIds) {
        Invoke-Step "rpm_lifecycle_readonly_smoke.ps1 -ProjectId $roProjectId" {
            & (Join-Path $scriptRoot 'rpm_lifecycle_readonly_smoke.ps1') -BaseUrl $BaseUrl -ProjectId $roProjectId
        }
    }
}

if ($IncludeBuild) {
    $repoRoot = Resolve-Path (Join-Path $scriptRoot '..\..')
    Invoke-Step 'mvn -pl ruoyi-modules/ruoyi-rpm -am test' {
        Push-Location $repoRoot
        try {
            if ($env:JAVA_HOME) {
                $env:Path = "$env:JAVA_HOME\bin;$env:Path"
            }
            mvn -pl ruoyi-modules/ruoyi-rpm -am test -q
        } finally {
            Pop-Location
        }
    }
    Invoke-Step 'npm run build:prod' {
        $plusUiRoot = Join-Path (Split-Path $repoRoot -Parent) 'plus-ui-ts'
        Push-Location $plusUiRoot
        try {
            npm run build:prod --silent
        } finally {
            Pop-Location
        }
    }
}

Write-Host "`n[rpm_integration_acceptance] summary" -ForegroundColor Cyan
Write-Host "  passed: $($passedSteps.Count)" -ForegroundColor Green
foreach ($p in $passedSteps) { Write-Host "    OK  $p" -ForegroundColor Green }
if ($failedSteps.Count -gt 0) {
    Write-Host "  failed: $($failedSteps.Count)" -ForegroundColor Red
    foreach ($f in $failedSteps) { Write-Host "    FAIL  $f" -ForegroundColor Red }
    exit 1
}
Write-Host '[rpm_integration_acceptance] all OK' -ForegroundColor Green
exit 0
