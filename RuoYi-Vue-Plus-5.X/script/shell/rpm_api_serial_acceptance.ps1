# RPM API serial acceptance (local dev): lifecycle query chain with assertions.
# Requires application-dev.yml: api-decrypt.enabled=false, captcha.enable=false (restart admin).
param(
    [string] $BaseUrl = "http://127.0.0.1:8080",
    [string] $Username = "admin",
    [string] $Password = "admin123",
    [string] $TenantId = "000000",
    [string] $ClientId = "e5cd7e4891bf95d1d19206ce24a7b32e",
    [string] $ProjectNameKeyword = "",
    [int] $PageSize = 5,
    [switch] $EnableTransitionAssert,
    [string] $TransitionProjectId = "",
    [switch] $AllowMutation
)

$ErrorActionPreference = "Stop"
$failures = New-Object System.Collections.Generic.List[string]

function Write-Step([string] $msg) {
    Write-Host "[rpm_api_accept] $msg" -ForegroundColor Cyan
}

function Add-Fail([string] $msg) {
    $failures.Add($msg)
    Write-Host "  FAIL: $msg" -ForegroundColor Red
}

function Assert-True([bool] $cond, [string] $msg) {
    if (-not $cond) {
        throw $msg
    }
}

function Assert-BizSuccess($resp, [string] $stepName) {
    Assert-True ($null -ne $resp) "$stepName empty response"
    if ($null -ne $resp.code) {
        Assert-True ([int]$resp.code -eq 200) "$stepName business code=$($resp.code), msg=$($resp.msg)"
    }
}

function OrDefault($value, $defaultValue) {
    if ($null -eq $value) { return $defaultValue }
    return $value
}

function Invoke-JsonPost([string] $uri, [hashtable] $obj) {
    $json = $obj | ConvertTo-Json -Compress -Depth 8
    return Invoke-RestMethod -Uri $uri -Method Post -ContentType "application/json;charset=UTF-8" -Body $json -TimeoutSec 30
}

function Invoke-JsonGet([string] $uri, [hashtable] $headers) {
    return Invoke-RestMethod -Uri $uri -Method Get -Headers $headers -TimeoutSec 30
}

function Invoke-JsonPut([string] $uri, [hashtable] $headers, $obj = $null) {
    if ($null -eq $obj) {
        return Invoke-RestMethod -Uri $uri -Method Put -Headers $headers -ContentType "application/json;charset=UTF-8" -Body "{}" -TimeoutSec 30
    }
    $json = $obj | ConvertTo-Json -Compress -Depth 8
    return Invoke-RestMethod -Uri $uri -Method Put -Headers $headers -ContentType "application/json;charset=UTF-8" -Body $json -TimeoutSec 30
}

try {
    Write-Step ("GET " + $BaseUrl + "/auth/code")
    $codeInfo = Invoke-RestMethod -Uri ($BaseUrl + "/auth/code") -Method Get -TimeoutSec 10
    $cap = $codeInfo.captchaEnabled
    if ($null -eq $cap -and $null -ne $codeInfo.data) {
        $cap = $codeInfo.data.captchaEnabled
    }
    $capColor = if ($cap) { "Yellow" } else { "Green" }
    Write-Host ("  captchaEnabled=" + $cap) -ForegroundColor $capColor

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
            # 兼容后端下划线风格返回
            $token = $loginResp.data.access_token
        }
    }
    Assert-True (-not [string]::IsNullOrWhiteSpace($token)) "login returned empty accessToken"
    Write-Host "  login OK" -ForegroundColor Green

    $authHeaders = @{
        Authorization = "Bearer " + $token
        clientid      = $ClientId
    }

    # 1) 项目列表链路：用于确认 RPM 主业务读接口可用
    $projectListUri = $BaseUrl + "/rpm/project/list?pageNum=1&pageSize=$PageSize"
    if (-not [string]::IsNullOrWhiteSpace($ProjectNameKeyword)) {
        $projectListUri += ("&projectName=" + [uri]::EscapeDataString($ProjectNameKeyword))
    }
    Write-Step ("GET " + $projectListUri)
    $projectResp = Invoke-JsonGet $projectListUri $authHeaders
    Assert-BizSuccess $projectResp "project list"
    $projectRows = @($projectResp.rows)
    Write-Host ("  OK total=" + (OrDefault $projectResp.total 0) + " rows=" + $projectRows.Count) -ForegroundColor Green

    # 优先取正式申报项目，便于核查审批渠道字段
    $pickedProject = $projectRows | Where-Object { $_.applyStatus -eq "2" } | Select-Object -First 1
    if ($null -eq $pickedProject) {
        $pickedProject = $projectRows | Select-Object -First 1
    }

    # 2) 审批管理列表：核查 formalApprovalChannel 字段与统计可用性
    $approvalUri = $BaseUrl + "/rpm/approval/manage/list?pageNum=1&pageSize=$PageSize"
    Write-Step ("GET " + $approvalUri)
    $approvalResp = Invoke-JsonGet $approvalUri $authHeaders
    Assert-BizSuccess $approvalResp "approval list"
    $approvalRows = @($approvalResp.rows)
    Write-Host ("  OK total=" + (OrDefault $approvalResp.total 0) + " rows=" + $approvalRows.Count) -ForegroundColor Green
    if ($approvalRows.Count -gt 0) {
        $firstFormal = $approvalRows | Where-Object { $_.applyStatus -eq "2" } | Select-Object -First 1
        if ($null -ne $firstFormal) {
            Assert-True (-not [string]::IsNullOrWhiteSpace($firstFormal.formalApprovalChannel)) "approval list formal row missing formalApprovalChannel"
            Write-Host ("  channel-check formalApprovalChannel=" + $firstFormal.formalApprovalChannel) -ForegroundColor Green
        }
    }

    # 3) 待办链路：本人待办 + 全部待办（若无 monitor 权限可能返回 403）
    $waitMineUri = $BaseUrl + "/workflow/task/pageByTaskWait?pageNum=1&pageSize=$PageSize"
    Write-Step ("GET " + $waitMineUri)
    $waitMineResp = Invoke-JsonGet $waitMineUri $authHeaders
    Assert-BizSuccess $waitMineResp "workflow pageByTaskWait"
    Write-Host ("  OK total=" + (OrDefault $waitMineResp.total 0)) -ForegroundColor Green

    $waitAllUri = $BaseUrl + "/workflow/task/pageByAllTaskWait?pageNum=1&pageSize=$PageSize"
    Write-Step ("GET " + $waitAllUri)
    try {
        $waitAllResp = Invoke-JsonGet $waitAllUri $authHeaders
        Assert-BizSuccess $waitAllResp "workflow pageByAllTaskWait"
        Write-Host ("  OK total=" + (OrDefault $waitAllResp.total 0)) -ForegroundColor Green
    } catch {
        Write-Host ("  WARN: pageByAllTaskWait may require workflow:task:monitor, skip strict assert. detail=" + $_.Exception.Message) -ForegroundColor Yellow
    }

    # 4) 关键状态查询：项目详情 + 过程追溯
    if ($null -ne $pickedProject -and $null -ne $pickedProject.projectId) {
        $targetProjectId = [string]$pickedProject.projectId
        $projectDetailUri = $BaseUrl + "/rpm/project/" + $targetProjectId
        Write-Step ("GET " + $projectDetailUri)
        $projectDetailResp = Invoke-JsonGet $projectDetailUri $authHeaders
        Assert-BizSuccess $projectDetailResp "project detail"
        Assert-True ($null -ne $projectDetailResp.data) "project detail data is empty (projectId=$targetProjectId)"
        Write-Host ("  OK projectId=" + $targetProjectId + " applyStatus=" + (OrDefault $projectDetailResp.data.applyStatus "")) -ForegroundColor Green

        $traceUri = $BaseUrl + "/rpm/project/" + $targetProjectId + "/processTrace/list"
        Write-Step ("GET " + $traceUri)
        $traceResp = Invoke-JsonGet $traceUri $authHeaders
        Assert-BizSuccess $traceResp "process trace list"
        $traceRows = @($traceResp.data)
        Write-Host ("  OK traceRows=" + $traceRows.Count) -ForegroundColor Green
    } else {
        Write-Host "  WARN: no project row found, skip project detail/process trace assertions." -ForegroundColor Yellow
    }

    # 5) 第二轮：可选状态流转断言（默认关闭）
    if ($EnableTransitionAssert) {
        Assert-True (-not [string]::IsNullOrWhiteSpace($TransitionProjectId)) "EnableTransitionAssert=true requires -TransitionProjectId"

        $transitionProjectId = $TransitionProjectId.Trim()
        Write-Step ("Transition assert target projectId=" + $transitionProjectId + ", allowMutation=" + $AllowMutation.IsPresent)

        $beforeDetail = Invoke-JsonGet ($BaseUrl + "/rpm/project/" + $transitionProjectId) $authHeaders
        Assert-BizSuccess $beforeDetail "transition project detail(before)"
        Assert-True ($null -ne $beforeDetail.data) "transition project detail(before) data is empty"
        $beforeApplyStatus = [string](OrDefault $beforeDetail.data.applyStatus "")
        $beforeProjectStatus = [string](OrDefault $beforeDetail.data.projectStatus "")
        Write-Host ("  before applyStatus=" + $beforeApplyStatus + " projectStatus=" + $beforeProjectStatus) -ForegroundColor Green

        $traceBefore = Invoke-JsonGet ($BaseUrl + "/rpm/project/" + $transitionProjectId + "/processTrace/list") $authHeaders
        Assert-BizSuccess $traceBefore "transition process trace(before)"
        Write-Host ("  before traceRows=" + (@($traceBefore.data)).Count) -ForegroundColor Green

        if ($AllowMutation) {
            Assert-True ($beforeApplyStatus -eq "0") "mutation mode only supports draft project (applyStatus=0), current=$beforeApplyStatus"
            Write-Step ("PUT " + $BaseUrl + "/rpm/project/submit/pre/" + $transitionProjectId)
            $preResp = Invoke-JsonPut ($BaseUrl + "/rpm/project/submit/pre/" + $transitionProjectId) $authHeaders
            Assert-BizSuccess $preResp "submit pre apply"

            $afterPreDetail = Invoke-JsonGet ($BaseUrl + "/rpm/project/" + $transitionProjectId) $authHeaders
            Assert-BizSuccess $afterPreDetail "transition project detail(after pre)"
            $afterPreApplyStatus = [string](OrDefault $afterPreDetail.data.applyStatus "")
            Assert-True ($afterPreApplyStatus -eq "1") "after submit pre, applyStatus should be 1 but got $afterPreApplyStatus"
            Write-Host "  mutation-step submitPre OK (applyStatus=1)" -ForegroundColor Green

            # 回滚到草稿：通过预申报驳回（审批管理接口）
            $rejectPayload = @{
                projectId = [long]$transitionProjectId
                approveResult = "REJECT"
                remark = "script rollback: transition assertion"
            }
            Write-Step ("PUT " + $BaseUrl + "/rpm/approval/manage/approve (rollback reject)")
            $rejectResp = Invoke-JsonPut ($BaseUrl + "/rpm/approval/manage/approve") $authHeaders $rejectPayload
            Assert-BizSuccess $rejectResp "rollback reject approve"

            $afterRollback = Invoke-JsonGet ($BaseUrl + "/rpm/project/" + $transitionProjectId) $authHeaders
            Assert-BizSuccess $afterRollback "transition project detail(after rollback)"
            $afterRollbackApplyStatus = [string](OrDefault $afterRollback.data.applyStatus "")
            Assert-True ($afterRollbackApplyStatus -eq "0") "after rollback reject, applyStatus should return 0 but got $afterRollbackApplyStatus"
            Write-Host "  mutation-step rollback OK (applyStatus restored to 0)" -ForegroundColor Green
        } else {
            Write-Host "  INFO: transition assert in read-only mode; set -AllowMutation to run submitPre+rollback checks." -ForegroundColor Yellow
        }
    }
} catch {
    Add-Fail($_.Exception.Message)
}

Write-Step ("Summary: failed=" + $failures.Count)
if ($failures.Count -gt 0) {
    foreach ($f in $failures) {
        Write-Host ("  - " + $f) -ForegroundColor Red
    }
    Write-Step "Done. exit 1."
    exit 1
}

Write-Step "Done. exit 0."
exit 0
