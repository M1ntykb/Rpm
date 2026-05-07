# Phase 2 linkage: HTTP assertions for S2-E2E-05 / S2-E2E-06 / S2-E2E-07 (submit validation only; no successful inserts).
# See docs/rpm_session_handoff.md "附录：阶段二最小端到端用例" and "阶段二联调执行顺序建议" step 1.
#
# Prerequisites (same as rpm_api_serial_acceptance.ps1):
# - ruoyi-admin running; dev profile: api-decrypt.enabled=false, captcha.enable=false
# - Recommended login: admin (super-admin passes submitter checks)
#
# Project selection:
# - Pass -ProjectId explicitly, OR
# - First row from GET /rpm/project/list?applyStatusEq=2&projectStatusEq=IN_PROGRESS&pageSize=5
#
# Exit: 0 all passed (or skipped with -AllowSkipIfNoInProgressProject); 1 on failure
param(
    [string] $BaseUrl = "http://127.0.0.1:8080",
    [string] $Username = "admin",
    [string] $Password = "123456",
    [string] $TenantId = "000000",
    [string] $ClientId = "e5cd7e4891bf95d1d19206ce24a7b32e",
    [string] $ProjectId = "",
    [switch] $DryRun,
    [switch] $AllowSkipIfNoInProgressProject
)

$ErrorActionPreference = "Stop"

if ($DryRun) {
    Write-Host "[rpm_phase2_submit] DryRun: no HTTP calls. Planned checks for S2-E2E-05/06/07:" -ForegroundColor Cyan
    Write-Host "  POST /rpm/project/statusRequest -> expect msg contains: 不允许申请变更为 (target PREPARING)" -ForegroundColor Gray
    Write-Host "  POST /rpm/project/statusRequest -> expect msg contains: 组合不在允许的变更范围内 (target COMPLETED, from IN_PROGRESS)" -ForegroundColor Gray
    Write-Host "  POST /rpm/project/changeRequest -> expect msg contains: 未检测到有效字段变化 (no target fields)" -ForegroundColor Gray
    Write-Host "  Project: -ProjectId or GET /rpm/project/list?applyStatusEq=2&projectStatusEq=IN_PROGRESS" -ForegroundColor Gray
    Write-Host "[rpm_phase2_submit] Done. exit 0 (DryRun)." -ForegroundColor Cyan
    exit 0
}

function Write-Step([string] $msg) {
    Write-Host "[rpm_phase2_submit] $msg" -ForegroundColor Cyan
}

function OrDefault($value, $defaultValue) {
    if ($null -eq $value) { return $defaultValue }
    return $value
}

function Invoke-JsonPost([string] $uri, [hashtable] $obj) {
    $json = $obj | ConvertTo-Json -Compress -Depth 8
    return Invoke-RestMethod -Uri $uri -Method Post -ContentType "application/json;charset=UTF-8" -Body $json -TimeoutSec 60
}

function Invoke-JsonPostWithHeaders([string] $uri, [hashtable] $headers, [hashtable] $obj) {
    $json = $obj | ConvertTo-Json -Compress -Depth 8
    return Invoke-RestMethod -Uri $uri -Method Post -Headers $headers -ContentType "application/json;charset=UTF-8" -Body $json -TimeoutSec 60
}

function Invoke-JsonGet([string] $uri, [hashtable] $headers) {
    return Invoke-RestMethod -Uri $uri -Method Get -Headers $headers -TimeoutSec 60
}

function Assert-True([bool] $cond, [string] $msg) {
    if (-not $cond) { throw $msg }
}

function Assert-BizSuccess($resp, [string] $stepName) {
    Assert-True ($null -ne $resp) "$stepName empty response"
    if ($null -ne $resp.code) {
        Assert-True ([int]$resp.code -eq 200) "$stepName business code=$($resp.code), msg=$($resp.msg)"
    }
}

function Assert-BizFailureContains($resp, [string] $stepName, [string] $substring) {
    Assert-True ($null -ne $resp) "$stepName empty response"
    $code = [int](OrDefault $resp.code 500)
    Assert-True ($code -ne 200) "$stepName expected failure but code=$code msg=$($resp.msg)"
    $msg = [string](OrDefault $resp.msg "")
    Assert-True (-not [string]::IsNullOrWhiteSpace($msg)) "$stepName empty failure msg"
    Assert-True ($msg.Contains($substring)) "$stepName msg mismatch. need='$substring' actual='$msg'"
    Write-Host ("  PASS: " + $stepName + " code=" + $code) -ForegroundColor Green
}

try {
    Write-Step ("GET " + $BaseUrl + "/auth/code")
    $null = Invoke-RestMethod -Uri ($BaseUrl + "/auth/code") -Method Get -TimeoutSec 10

    Write-Step ("POST " + $BaseUrl + "/auth/login")
    $loginBody = @{
        clientId  = $ClientId
        grantType = "password"
        tenantId  = $TenantId
        username  = $Username
        password  = $Password
    }
    $loginResp = Invoke-JsonPost ($BaseUrl + "/auth/login") $loginBody
    Assert-BizSuccess $loginResp "login"
    $token = $null
    if ($null -ne $loginResp.data) {
        if (-not [string]::IsNullOrWhiteSpace([string]$loginResp.data.accessToken)) {
            $token = $loginResp.data.accessToken
        } elseif (-not [string]::IsNullOrWhiteSpace([string]$loginResp.data.access_token)) {
            $token = $loginResp.data.access_token
        }
    }
    Assert-True (-not [string]::IsNullOrWhiteSpace($token)) "login returned empty accessToken"

    $authHeaders = @{
        Authorization = "Bearer " + $token
        clientid      = $ClientId
    }

    $resolvedId = $ProjectId.Trim()
    if ([string]::IsNullOrWhiteSpace($resolvedId)) {
        $listUri = $BaseUrl + "/rpm/project/list?pageNum=1&pageSize=5&applyStatusEq=2&projectStatusEq=IN_PROGRESS"
        Write-Step ("GET " + $listUri)
        $listResp = Invoke-JsonGet $listUri $authHeaders
        Assert-BizSuccess $listResp "project list (in progress)"
        $rows = @($listResp.rows)
        if ($rows.Count -gt 0 -and $null -ne $rows[0].projectId) {
            $resolvedId = [string]$rows[0].projectId
        }
    }

    if ([string]::IsNullOrWhiteSpace($resolvedId)) {
        $hint = "No IN_PROGRESS project found (pass -ProjectId or ensure DB has apply_status=2 and project_status=IN_PROGRESS). Demo: projectId=400003 in rpm_session_handoff."
        if ($AllowSkipIfNoInProgressProject) {
            Write-Host ("  WARN: " + $hint + " Skipping S2-E2E-05/06/07.") -ForegroundColor Yellow
            Write-Step "Done. exit 0 (skip)."
            exit 0
        }
        throw $hint
    }

    Write-Host ("  using projectId=" + $resolvedId) -ForegroundColor Cyan

    $pidLong = [long]$resolvedId

    # S2-E2E-05: forbidden target PREPARING
    $body05 = @{
        projectId       = $pidLong
        toProjectStatus = "PREPARING"
        applyReason     = "rpm_phase2_e2e_submit_http S2-E2E-05"
        startWorkflow   = $false
    }
    Write-Step ("POST " + $BaseUrl + "/rpm/project/statusRequest (S2-E2E-05)")
    $r05 = Invoke-JsonPostWithHeaders ($BaseUrl + "/rpm/project/statusRequest") $authHeaders $body05
    Assert-BizFailureContains $r05 "S2-E2E-05 forbidden target" "不允许申请变更为"

    # S2-E2E-06: IN_PROGRESS -> COMPLETED not in transition whitelist
    $body06 = @{
        projectId       = $pidLong
        toProjectStatus = "COMPLETED"
        applyReason     = "rpm_phase2_e2e_submit_http S2-E2E-06"
        startWorkflow   = $false
    }
    Write-Step ("POST " + $BaseUrl + "/rpm/project/statusRequest (S2-E2E-06)")
    $r06 = Invoke-JsonPostWithHeaders ($BaseUrl + "/rpm/project/statusRequest") $authHeaders $body06
    Assert-BizFailureContains $r06 "S2-E2E-06 transition not allowed" "组合不在允许的变更范围内"

    # S2-E2E-07: change request with no effective field deltas (all targets null => after == before)
    $body07 = @{
        projectId     = $pidLong
        changeContent = "rpm_phase2_e2e_submit_http S2-E2E-07 (no field deltas)"
        startWorkflow = $false
    }
    Write-Step ("POST " + $BaseUrl + "/rpm/project/changeRequest (S2-E2E-07)")
    $r07 = Invoke-JsonPostWithHeaders ($BaseUrl + "/rpm/project/changeRequest") $authHeaders $body07
    Assert-BizFailureContains $r07 "S2-E2E-07 no effective diff" "未检测到有效字段变化"

    Write-Step "Done. exit 0. (S2-E2E-05/06/07 HTTP OK)"
    exit 0
} catch {
    Write-Host ("  FATAL: " + $_.Exception.Message) -ForegroundColor Red
    exit 1
}
