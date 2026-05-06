# RPM API serial acceptance (local dev): lifecycle query chain with assertions.
# Requires application-dev.yml: api-decrypt.enabled=false, captcha.enable=false (restart admin).
# Default admin password 123456 matches common local ry_vue_5.x; override -Password if yours differs.
param(
    [string] $BaseUrl = "http://127.0.0.1:8080",
    [string] $Username = "admin",
    [string] $Password = "123456",
    [string] $TenantId = "000000",
    [string] $ClientId = "e5cd7e4891bf95d1d19206ce24a7b32e",
    [string] $ProjectNameKeyword = "",
    [int] $PageSize = 5,
    [int] $TraceMaxRows = 200,
    [switch] $QuickMode,
    [switch] $EnableTransitionAssert,
    [string] $TransitionProjectId = "",
    [switch] $AllowMutation,
    [switch] $EnableIdempotentAssert,
    [string] $IdempotentProjectId = "",
    [string] $IdempotentToStatus = "SUSPENDED"
)

$ErrorActionPreference = "Stop"
$failures = New-Object System.Collections.Generic.List[string]
$passCount = 0

function Write-Step([string] $msg) {
    Write-Host "[rpm_api_accept] $msg" -ForegroundColor Cyan
}

function Add-Fail([string] $msg) {
    $failures.Add($msg)
    Write-Host "  FAIL: $msg" -ForegroundColor Red
}

function Mark-Pass([string] $name) {
    $script:passCount++
    Write-Host ("  PASS[" + $script:passCount + "]: " + $name) -ForegroundColor Green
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

function Invoke-JsonPostWithHeaders([string] $uri, [hashtable] $headers, [hashtable] $obj) {
    $json = $obj | ConvertTo-Json -Compress -Depth 8
    return Invoke-RestMethod -Uri $uri -Method Post -Headers $headers -ContentType "application/json;charset=UTF-8" -Body $json -TimeoutSec 30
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

function Invoke-BinaryPostProbe([string] $uri, [hashtable] $headers, [string] $stepName) {
    try {
        Invoke-RestMethod -Uri $uri -Method Post -Headers $headers -TimeoutSec 30 | Out-Null
        Write-Host ("  OK " + $stepName + " endpoint reachable") -ForegroundColor Green
        return
    } catch {
        if ($_.Exception.Response) {
            $statusCode = $_.Exception.Response.StatusCode.value__
            if ($statusCode -eq 200) {
                Write-Host ("  OK " + $stepName + " binary response") -ForegroundColor Green
                return
            }
            if ($statusCode -eq 403) {
                throw ($stepName + " permission denied (403)")
            }
            if ($statusCode -ge 500) {
                throw ($stepName + " server error (status=" + $statusCode + ")")
            }
        }
        throw
    }
}

function Get-FailureBucket([string] $msg) {
    if ([string]::IsNullOrWhiteSpace($msg)) { return "OTHER" }
    $m = $msg.ToLowerInvariant()
    if ($m.Contains("/auth/code") -or $m.Contains("login") -or $m.Contains("connect") -or $m.Contains("远程服务")) { return "HTTP_AUTH" }
    if ($m.Contains("workflow") -or $m.Contains("taskwait") -or $m.Contains("task")) { return "WORKFLOW" }
    if ($m.Contains("statusrequest") -or $m.Contains("changerequest") -or $m.Contains("idempotent")) { return "IDEMPOTENT" }
    if ($m.Contains("transition") -or $m.Contains("submit pre") -or $m.Contains("rollback")) { return "TRANSITION" }
    if ($m.Contains("project") -or $m.Contains("approval")) { return "RPM_API" }
    return "OTHER"
}

function Get-FailureBucketLabel([string] $bucket) {
    switch ($bucket) {
        "HTTP_AUTH" { return "auth_or_connectivity" }
        "WORKFLOW"  { return "workflow_or_permission" }
        "RPM_API"   { return "rpm_business_api" }
        "TRANSITION" { return "transition_rollback" }
        "IDEMPOTENT" { return "duplicate_submit_idempotent" }
        default { return "other" }
    }
}

try {
    if ($TraceMaxRows -lt 1) {
        Write-Host ("  WARN: TraceMaxRows=" + $TraceMaxRows + " is too small, normalize to 1") -ForegroundColor Yellow
        $TraceMaxRows = 1
    } elseif ($TraceMaxRows -gt 5000) {
        Write-Host ("  WARN: TraceMaxRows=" + $TraceMaxRows + " is too large, normalize to 5000") -ForegroundColor Yellow
        $TraceMaxRows = 5000
    }
    Write-Host ("  traceMaxRows=" + $TraceMaxRows) -ForegroundColor Cyan
    Write-Host ("  quickMode=" + $QuickMode.IsPresent) -ForegroundColor Cyan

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
    Mark-Pass "auth login"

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
    Mark-Pass "project list"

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
    Mark-Pass "approval list"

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
    Mark-Pass "workflow todo list"

    if ($QuickMode) {
        Write-Host "  INFO: quick mode enabled, skip deep trace/export and mutation assertions." -ForegroundColor Yellow
        Write-Step ("Summary: failed=" + $failures.Count)
        Write-Host "[rpm_api_accept] duty digest:" -ForegroundColor Cyan
        Write-Host ("  checks_passed=" + $passCount) -ForegroundColor Green
        $failedColor = "Green"
        if ($failures.Count -gt 0) { $failedColor = "Red" }
        Write-Host ("  checks_failed=" + $failures.Count) -ForegroundColor $failedColor
        if ($failures.Count -gt 0) {
            foreach ($f in $failures) {
                Write-Host ("  - " + $f) -ForegroundColor Red
            }
            Write-Step "Done. exit 1."
            exit 1
        }
        Write-Step "Done. exit 0."
        exit 0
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

        $timeWindowEnd = [DateTime]::Now
        $timeWindowBegin = $timeWindowEnd.AddYears(-10)
        $traceUri = $BaseUrl + "/rpm/project/" + $targetProjectId + "/processTrace/list?operateTimeBegin=" + `
            [uri]::EscapeDataString($timeWindowBegin.ToString("yyyy-MM-dd HH:mm:ss")) + `
            "&operateTimeEnd=" + [uri]::EscapeDataString($timeWindowEnd.ToString("yyyy-MM-dd HH:mm:ss")) + `
            "&maxRows=" + $TraceMaxRows
        Write-Step ("GET " + $traceUri)
        $traceResp = Invoke-JsonGet $traceUri $authHeaders
        Assert-BizSuccess $traceResp "process trace list"
        $traceRows = @($traceResp.data)
        Write-Host ("  OK traceRows=" + $traceRows.Count) -ForegroundColor Green

        $traceExportUri = $BaseUrl + "/rpm/project/" + $targetProjectId + "/processTrace/export?traceType=STATUS_LOG&operateTimeBegin=" + `
            [uri]::EscapeDataString($timeWindowBegin.ToString("yyyy-MM-dd HH:mm:ss")) + `
            "&operateTimeEnd=" + [uri]::EscapeDataString($timeWindowEnd.ToString("yyyy-MM-dd HH:mm:ss")) + `
            "&maxRows=" + $TraceMaxRows
        Write-Step ("POST " + $traceExportUri)
        Invoke-BinaryPostProbe $traceExportUri $authHeaders "processTrace export"

        $statusLogFilterUri = $BaseUrl + "/rpm/project/" + $targetProjectId + "/statusLog/list?changeType=PROJECT_STATUS&operateTimeBegin=" + `
            [uri]::EscapeDataString($timeWindowBegin.ToString("yyyy-MM-dd HH:mm:ss")) + `
            "&operateTimeEnd=" + [uri]::EscapeDataString($timeWindowEnd.ToString("yyyy-MM-dd HH:mm:ss")) + `
            "&maxRows=" + $TraceMaxRows
        Write-Step ("GET " + $statusLogFilterUri)
        $statusLogFilterResp = Invoke-JsonGet $statusLogFilterUri $authHeaders
        Assert-BizSuccess $statusLogFilterResp "statusLog list filtered"
        Write-Host ("  OK statusLogFilteredRows=" + (@($statusLogFilterResp.data)).Count) -ForegroundColor Green

        $statusLogExportUri = $BaseUrl + "/rpm/project/" + $targetProjectId + "/statusLog/export?changeType=PROJECT_STATUS&operateTimeBegin=" + `
            [uri]::EscapeDataString($timeWindowBegin.ToString("yyyy-MM-dd HH:mm:ss")) + `
            "&operateTimeEnd=" + [uri]::EscapeDataString($timeWindowEnd.ToString("yyyy-MM-dd HH:mm:ss")) + `
            "&maxRows=" + $TraceMaxRows
        Write-Step ("POST " + $statusLogExportUri)
        Invoke-BinaryPostProbe $statusLogExportUri $authHeaders "statusLog export"
        Mark-Pass "project detail and trace"
    } else {
        Write-Host "  WARN: no project row found, skip project detail/process trace assertions." -ForegroundColor Yellow
    }

    # 4.1) 成果归集导出（筛选参数口径）
    if ($null -ne $pickedProject -and $null -ne $pickedProject.projectId) {
        $targetProjectId = [string]$pickedProject.projectId
        $achvExportUri = $BaseUrl + "/rpm/project/achievementCollection/export?projectId=" + $targetProjectId + "&achvTitle="
        Write-Step ("POST " + $achvExportUri)
        Invoke-BinaryPostProbe $achvExportUri $authHeaders "achievement collection export"
        Mark-Pass "achievement collection export"

        $achvExportCompatUri = $BaseUrl + "/rpm/project/achievementCollection/export/" + $targetProjectId
        Write-Step ("POST " + $achvExportCompatUri)
        Invoke-BinaryPostProbe $achvExportCompatUri $authHeaders "achievement collection export compat"
        Mark-Pass "achievement collection export compat"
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
            Mark-Pass "transition assert mutation chain"
        } else {
            Write-Host "  INFO: transition assert in read-only mode; set -AllowMutation to run submitPre+rollback checks." -ForegroundColor Yellow
            Mark-Pass "transition assert read-only"
        }
    }

    # 6) 第三轮：可选重复提交幂等断言（默认关闭，写模式）
    if ($EnableIdempotentAssert) {
        Assert-True ($AllowMutation.IsPresent) "EnableIdempotentAssert=true requires -AllowMutation (this assertion writes approval requests)"
        Assert-True (-not [string]::IsNullOrWhiteSpace($IdempotentProjectId)) "EnableIdempotentAssert=true requires -IdempotentProjectId"

        $idemProjectId = $IdempotentProjectId.Trim()
        Write-Step ("Idempotent assert target projectId=" + $idemProjectId + ", toStatus=" + $IdempotentToStatus)

        $idemProjectDetail = Invoke-JsonGet ($BaseUrl + "/rpm/project/" + $idemProjectId) $authHeaders
        Assert-BizSuccess $idemProjectDetail "idempotent project detail"
        Assert-True ($null -ne $idemProjectDetail.data) "idempotent project detail data is empty"
        $idemApplyStatus = [string](OrDefault $idemProjectDetail.data.applyStatus "")
        $idemProjectStatus = [string](OrDefault $idemProjectDetail.data.projectStatus "")
        Assert-True ($idemApplyStatus -ne "0") "idempotent assert requires non-draft project (applyStatus!=0), current=$idemApplyStatus"
        Assert-True (($idemProjectStatus -ne "COMPLETED") -and ($idemProjectStatus -ne "CLOSED") -and ($idemProjectStatus -ne "ARCHIVED")) `
            "idempotent assert requires non-terminal project status, current=$idemProjectStatus"

        $stamp = [DateTime]::Now.ToString("yyyyMMddHHmmss")

        # 6.1 状态变更申请重复提交：若首提成功，二提应被业务拒绝；若首提即命中同类待审批，也视为通过
        $statusReqPayload = @{
            projectId       = [long]$idemProjectId
            toProjectStatus = $IdempotentToStatus
            applyReason     = "script idempotent status req $stamp"
            startWorkflow   = $false
        }
        Write-Step ("POST " + $BaseUrl + "/rpm/project/statusRequest (twice)")
        $statusFirst = Invoke-JsonPostWithHeaders ($BaseUrl + "/rpm/project/statusRequest") $authHeaders $statusReqPayload
        $statusFirstCode = [int](OrDefault $statusFirst.code 500)
        $statusFirstMsg = [string](OrDefault $statusFirst.msg "")
        if ($statusFirstCode -ne 200) {
            Assert-True (-not [string]::IsNullOrWhiteSpace($statusFirstMsg)) "statusRequest first submit failed without message: code=$statusFirstCode"
            Write-Host ("  idempotent-status: first call already blocked (msg=" + $statusFirstMsg + ")") -ForegroundColor Yellow
        } else {
            $statusSecond = Invoke-JsonPostWithHeaders ($BaseUrl + "/rpm/project/statusRequest") $authHeaders $statusReqPayload
            $statusSecondCode = [int](OrDefault $statusSecond.code 500)
            $statusSecondMsg = [string](OrDefault $statusSecond.msg "")
            Assert-True ($statusSecondCode -ne 200) "statusRequest duplicate submit should be rejected"
            Assert-True (-not [string]::IsNullOrWhiteSpace($statusSecondMsg)) "statusRequest duplicate reject message is empty"
            Write-Host "  idempotent-status: second call blocked as expected" -ForegroundColor Green
        }

        # 6.2 字段变更申请重复提交：同上语义
        $changeReqPayload = @{
            projectId             = [long]$idemProjectId
            changeContent         = "script idempotent change req $stamp"
            targetProgressPlan    = ("script-idempotent-progress-" + $stamp)
            startWorkflow         = $false
        }
        Write-Step ("POST " + $BaseUrl + "/rpm/project/changeRequest (twice)")
        $changeFirst = Invoke-JsonPostWithHeaders ($BaseUrl + "/rpm/project/changeRequest") $authHeaders $changeReqPayload
        $changeFirstCode = [int](OrDefault $changeFirst.code 500)
        $changeFirstMsg = [string](OrDefault $changeFirst.msg "")
        if ($changeFirstCode -ne 200) {
            Assert-True (-not [string]::IsNullOrWhiteSpace($changeFirstMsg)) "changeRequest first submit failed without message: code=$changeFirstCode"
            Write-Host ("  idempotent-change: first call already blocked (msg=" + $changeFirstMsg + ")") -ForegroundColor Yellow
        } else {
            $changeSecond = Invoke-JsonPostWithHeaders ($BaseUrl + "/rpm/project/changeRequest") $authHeaders $changeReqPayload
            $changeSecondCode = [int](OrDefault $changeSecond.code 500)
            $changeSecondMsg = [string](OrDefault $changeSecond.msg "")
            Assert-True ($changeSecondCode -ne 200) "changeRequest duplicate submit should be rejected"
            Assert-True (-not [string]::IsNullOrWhiteSpace($changeSecondMsg)) "changeRequest duplicate reject message is empty"
            Write-Host "  idempotent-change: second call blocked as expected" -ForegroundColor Green
        }
        Mark-Pass "idempotent assert"
    }
} catch {
    Add-Fail($_.Exception.Message)
}

Write-Step ("Summary: failed=" + $failures.Count)
Write-Host "[rpm_api_accept] duty digest:" -ForegroundColor Cyan
Write-Host ("  checks_passed=" + $passCount) -ForegroundColor Green
$failedColor = "Green"
if ($failures.Count -gt 0) { $failedColor = "Red" }
Write-Host ("  checks_failed=" + $failures.Count) -ForegroundColor $failedColor
if ($failures.Count -gt 0) {
    $bucket = @{}
    foreach ($f in $failures) {
        $k = Get-FailureBucket([string]$f)
        if (-not $bucket.ContainsKey($k)) { $bucket[$k] = 0 }
        $bucket[$k] = [int]$bucket[$k] + 1
    }
    foreach ($k in @("HTTP_AUTH", "WORKFLOW", "RPM_API", "TRANSITION", "IDEMPOTENT", "OTHER")) {
        if ($bucket.ContainsKey($k)) {
            $label = Get-FailureBucketLabel($k)
            Write-Host ("  fail_type_" + $k + "=" + $bucket[$k] + " (" + $label + ")") -ForegroundColor Yellow
        }
    }
}
if ($failures.Count -gt 0) {
    foreach ($f in $failures) {
        Write-Host ("  - " + $f) -ForegroundColor Red
    }
    Write-Step "Done. exit 1."
    exit 1
}

Write-Step "Done. exit 0."
exit 0
