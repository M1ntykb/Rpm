# Phase 2 linkage (writable): HTTP E2E for rpm_project_status_request — S2-E2E-02 驳回 / S2-E2E-03 撤销 / S2-E2E-01 通过
# See docs/rpm_lifecycle_acceptance.md §7.5 and docs/rpm_session_handoff.md 附录 阶段二.
#
# Accounts:
#   -Username / -Password        : submits status requests (must satisfy submitter rules: leader / createBy / rpm_manager / rpm_admin / super-admin)
#   -TaskUsername / -TaskPassword : 待办办理人（pageByTaskWait 按 processed_by=当前用户 + flow_status=waiting）。
#                                  种子流程 admin_approve 节点为 role:2003（科研管理员），默认请用 rpm_admin；勿用 rpm_manager（无该节点待办）。
#                                  若显式传空字符串需与 -Username 同账号且该账号在待办列表中（一般仅调试用）。
#   -MonitorUsername / -MonitorPassword : account with workflow:task:monitor; uses pageByAllTaskWait to find draft/waiting tasks by businessId.
#                                         Default monitor user rpm_admin; password defaults to -Password when -MonitorPassword omitted.
#
# Writes DB / flow: each enabled scenario submits a real IN_PROGRESS -> SUSPENDED status request with startWorkflow=true.
#
param(
    [string] $BaseUrl = "http://127.0.0.1:8080",
    [string] $Username = "admin",
    [string] $Password = "123456",
    [string] $TaskUsername = "rpm_admin",
    [string] $TaskPassword = "",
    [string] $MonitorUsername = "rpm_admin",
    [string] $MonitorPassword = "",
    [string] $TenantId = "000000",
    [string] $ClientId = "e5cd7e4891bf95d1d19206ce24a7b32e",
    [string] $ProjectId = "",
    [int] $TaskPollSeconds = 25,
    [switch] $Reject,
    [switch] $Cancel,
    [switch] $Approve,
    [switch] $DryRun,
    [switch] $AllowSkipIfNoInProgressProject
)

$ErrorActionPreference = "Stop"
$script:RpmHttpUserAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"

if (-not $Reject.IsPresent -and -not $Cancel.IsPresent -and -not $Approve.IsPresent) {
    $Reject = $true
    $Cancel = $true
}

if ($DryRun) {
    Write-Host "[rpm_phase2_wf] DryRun: no HTTP. Scenarios enabled: Reject=$Reject Cancel=$Cancel Approve=$Approve" -ForegroundColor Cyan
    Write-Host "  Submitter: -Username / -Password" -ForegroundColor Gray
    Write-Host "  Task user (optional): -TaskUsername / -TaskPassword — must own workflow task (processed_by)" -ForegroundColor Gray
    Write-Host "  Monitor (pageByAllTaskWait): -MonitorUsername / -MonitorPassword (default user rpm_admin)" -ForegroundColor Gray
    Write-Host "  Flow: POST /rpm/project/statusRequest (to SUSPENDED, startWorkflow=true)" -ForegroundColor Gray
    Write-Host "  Reject: GET getBackTaskNode -> POST /workflow/task/backProcess" -ForegroundColor Gray
    Write-Host "  Cancel: PUT /workflow/instance/cancelProcessApply (businessId=requestId string, initiator only)" -ForegroundColor Gray
    Write-Host "  Approve: POST /workflow/task/completeTask (PASS) — project becomes SUSPENDED; use disposable IN_PROGRESS project" -ForegroundColor Gray
    Write-Host "[rpm_phase2_wf] Done. exit 0 (DryRun)." -ForegroundColor Cyan
    exit 0
}

function Write-Step([string] $msg) {
    Write-Host "[rpm_phase2_wf] $msg" -ForegroundColor Cyan
}

function OrDefault($value, $defaultValue) {
    if ($null -eq $value) { return $defaultValue }
    return $value
}

function Merge-Headers([hashtable] $headers) {
    $h = @{ "User-Agent" = $script:RpmHttpUserAgent }
    if ($null -ne $headers) {
        foreach ($k in $headers.Keys) { $h[$k] = $headers[$k] }
    }
    return $h
}

function Invoke-JsonPost([string] $uri, [hashtable] $obj) {
    $json = $obj | ConvertTo-Json -Compress -Depth 12
    return Invoke-RestMethod -Uri $uri -Method Post -Headers (Merge-Headers $null) -ContentType "application/json;charset=UTF-8" -Body $json -TimeoutSec 120
}

function Invoke-JsonPostWithHeaders([string] $uri, [hashtable] $headers, [hashtable] $obj) {
    $json = $obj | ConvertTo-Json -Compress -Depth 12
    return Invoke-RestMethod -Uri $uri -Method Post -Headers (Merge-Headers $headers) -ContentType "application/json;charset=UTF-8" -Body $json -TimeoutSec 120
}

function Invoke-JsonPutWithHeaders([string] $uri, [hashtable] $headers, [hashtable] $obj) {
    $json = $obj | ConvertTo-Json -Compress -Depth 12
    return Invoke-RestMethod -Uri $uri -Method Put -Headers (Merge-Headers $headers) -ContentType "application/json;charset=UTF-8" -Body $json -TimeoutSec 120
}

function Invoke-JsonGet([string] $uri, [hashtable] $headers) {
    return Invoke-RestMethod -Uri $uri -Method Get -Headers (Merge-Headers $headers) -TimeoutSec 120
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

function Get-LoginHeaders([string] $user, [string] $pass) {
    $loginBody = @{
        clientId  = $ClientId
        grantType = "password"
        tenantId  = $TenantId
        username  = $user
        password  = $pass
    }
    $loginResp = Invoke-JsonPost ($BaseUrl + "/auth/login") $loginBody
    Assert-BizSuccess $loginResp "login($user)"
    $token = $null
    if ($null -ne $loginResp.data) {
        if (-not [string]::IsNullOrWhiteSpace([string]$loginResp.data.accessToken)) {
            $token = $loginResp.data.accessToken
        } elseif (-not [string]::IsNullOrWhiteSpace([string]$loginResp.data.access_token)) {
            $token = $loginResp.data.access_token
        }
    }
    Assert-True (-not [string]::IsNullOrWhiteSpace($token)) "login($user) empty accessToken"
    return @{
        Authorization = "Bearer " + $token
        clientid      = $ClientId
    }
}

function Resolve-ProjectId([hashtable] $headers) {
    $resolved = $ProjectId.Trim()
    if (-not [string]::IsNullOrWhiteSpace($resolved)) { return $resolved }
    $listUri = $BaseUrl + "/rpm/project/list?pageNum=1&pageSize=5&applyStatusEq=2&projectStatusEq=IN_PROGRESS"
    Write-Step ("GET " + $listUri)
    $listResp = Invoke-JsonGet $listUri $headers
    Assert-BizSuccess $listResp "project list (in progress)"
    $rows = @($listResp.rows)
    if ($rows.Count -gt 0 -and $null -ne $rows[0].projectId) {
        return [string]$rows[0].projectId
    }
    return ""
}

function Submit-StatusRequest([hashtable] $headers, [string] $projectId, [string] $stamp) {
    $body = @{
        projectId       = [long]$projectId
        toProjectStatus = "SUSPENDED"
        applyReason     = ("rpm_phase2_e2e_workflow_http " + $stamp)
        startWorkflow   = $true
    }
    Write-Step ("POST " + $BaseUrl + "/rpm/project/statusRequest (submit stamp=" + $stamp + ")")
    $resp = Invoke-JsonPostWithHeaders ($BaseUrl + "/rpm/project/statusRequest") $headers $body
    Assert-BizSuccess $resp "statusRequest submit"
}

function Get-LatestRequestId([hashtable] $headers, [string] $projectId, [string] $stamp) {
    $listUri = $BaseUrl + "/rpm/project/statusRequest/list?projectId=" + [uri]::EscapeDataString($projectId) + "&pageNum=1&pageSize=20"
    $listResp = Invoke-JsonGet $listUri $headers
    Assert-BizSuccess $listResp "statusRequest list"
    foreach ($row in @($listResp.rows)) {
        $reason = [string](OrDefault $row.applyReason "")
        $st = [string](OrDefault $row.requestStatus "")
        if ($reason.Contains($stamp) -and $st -eq "SUBMITTED") {
            return [long]$row.requestId
        }
    }
    throw ("Could not find SUBMITTED status request with stamp in applyReason. stamp=" + $stamp)
}

function Wait-FlowInstanceId([hashtable] $headers, [long] $requestId) {
    $deadline = [DateTime]::UtcNow.AddSeconds($TaskPollSeconds)
    while ([DateTime]::UtcNow -lt $deadline) {
        $one = Invoke-JsonGet ($BaseUrl + "/rpm/project/statusRequest/" + $requestId) $headers
        Assert-BizSuccess $one "statusRequest getInfo"
        $data = $one.data
        if ($null -ne $data -and $null -ne $data.flowInstanceId) {
            $fid = $data.flowInstanceId
            if ($fid -gt 0) { return [long]$fid }
        }
        Start-Sleep -Seconds 1
    }
    throw ("flowInstanceId still empty after " + $TaskPollSeconds + "s for requestId=" + $requestId + " — check flow_definition publish and workflow config")
}

function Find-WaitTask([hashtable] $taskHeaders, [string] $businessIdStr) {
    $uri = $BaseUrl + "/workflow/task/pageByTaskWait?pageNum=1&pageSize=30&flowCode=" + [uri]::EscapeDataString("rpm_project_status_request")
    $deadline = [DateTime]::UtcNow.AddSeconds($TaskPollSeconds)
    while ([DateTime]::UtcNow -lt $deadline) {
        $resp = Invoke-JsonGet $uri $taskHeaders
        Assert-BizSuccess $resp "pageByTaskWait"
        foreach ($r in @($resp.rows)) {
            if ([string]$r.businessId -eq $businessIdStr) {
                return $r
            }
        }
        Start-Sleep -Seconds 1
    }
    throw ("No todo task for flowCode=rpm_project_status_request businessId=" + $businessIdStr + ". Assign -TaskUsername to the first-node assignee, or fix flow candidate.")
}

function Complete-DraftSubmit-IfNeeded([hashtable] $submitterHeaders, [hashtable] $monitorHeaders, [string] $businessIdStr) {
    $flowCode = "rpm_project_status_request"
    $uriAll = $BaseUrl + "/workflow/task/pageByAllTaskWait?pageNum=1&pageSize=30&flowCode=" + [uri]::EscapeDataString($flowCode)
    $deadline = [DateTime]::UtcNow.AddSeconds($TaskPollSeconds)
    while ([DateTime]::UtcNow -lt $deadline) {
        $resp = Invoke-JsonGet $uriAll $monitorHeaders
        Assert-BizSuccess $resp "pageByAllTaskWait(draft-check)"
        $row = $null
        foreach ($r in @($resp.rows)) {
            if ([string]$r.businessId -eq $businessIdStr) { $row = $r; break }
        }
        if ($null -eq $row) {
            Start-Sleep -Seconds 1
            continue
        }
        $fs = [string](OrDefault $row.flowStatus "")
        if ($fs -eq "waiting") { return }
        if ($fs -eq "draft") {
            $taskIdLong = [long]$row.id
            $completeBody = @{
                taskId        = $taskIdLong
                message       = "rpm_phase2_e2e_workflow_http advance draft submit"
                messageType   = @("1")
                variables     = @{ ignore = $true }
                assigneeMap   = @{}
                flowCopyList  = @()
            }
            Write-Step ("POST /workflow/task/completeTask (draft->waiting) taskId=" + $taskIdLong)
            $ar = Invoke-JsonPostWithHeaders ($BaseUrl + "/workflow/task/completeTask") $submitterHeaders $completeBody
            Assert-BizSuccess $ar "completeTask(draft)"
            Start-Sleep -Seconds 1
            continue
        }
        throw ("Unexpected flowStatus=" + $fs + " businessId=" + $businessIdStr)
    }
    throw ("Timeout: could not reach waiting task for businessId=" + $businessIdStr + " (monitor + submitter complete draft?)")
}

function Get-TaskHeaders([hashtable] $submitterHeaders) {
    $tu = $TaskUsername.Trim()
    if ([string]::IsNullOrWhiteSpace($tu)) { return $submitterHeaders }
    $tp = $TaskPassword
    if ([string]::IsNullOrWhiteSpace($tp)) { $tp = $Password }
    return (Get-LoginHeaders $tu $tp)
}

try {
    $null = Invoke-RestMethod -Uri ($BaseUrl + "/auth/code") -Method Get -Headers (Merge-Headers $null) -TimeoutSec 10

    $submitterHeaders = Get-LoginHeaders $Username $Password
    # 勿用 $pid：PowerShell 自动变量只读（当前进程 ID）
    $resolvedProjectId = Resolve-ProjectId $submitterHeaders
    if ([string]::IsNullOrWhiteSpace($resolvedProjectId)) {
        $hint = "No IN_PROGRESS formal project; pass -ProjectId or seed data (e.g. 400003)."
        if ($AllowSkipIfNoInProgressProject) {
            Write-Host ("  WARN: " + $hint + " Skip workflow E2E.") -ForegroundColor Yellow
            exit 0
        }
        throw $hint
    }
    Write-Host ("  projectId=" + $resolvedProjectId) -ForegroundColor Green

    $taskHeadersBase = Get-TaskHeaders $submitterHeaders
    $monPass = $MonitorPassword
    if ([string]::IsNullOrWhiteSpace($monPass)) { $monPass = $Password }
    $monitorHeaders = Get-LoginHeaders $MonitorUsername.Trim() $monPass

    if ($Reject.IsPresent) {
        $stamp = "RJ-" + [DateTime]::UtcNow.ToString("yyyyMMddHHmmssfff")
        Submit-StatusRequest $submitterHeaders $resolvedProjectId $stamp
        $rid = Get-LatestRequestId $submitterHeaders $resolvedProjectId $stamp
        $null = Wait-FlowInstanceId $submitterHeaders $rid
        $biz = [string]$rid
        Complete-DraftSubmit-IfNeeded $submitterHeaders $monitorHeaders $biz
        $taskHeaders = $taskHeadersBase
        $taskRow = Find-WaitTask $taskHeaders $biz
        $tid = $taskRow.id
        $nodeCode = [string]$taskRow.nodeCode
        $taskIdLong = [long]$tid

        $backNodesUri = $BaseUrl + "/workflow/task/getBackTaskNode/" + $taskIdLong + "/" + [uri]::EscapeDataString($nodeCode)
        Write-Step ("GET " + $backNodesUri)
        $bn = Invoke-JsonGet $backNodesUri $taskHeaders
        Assert-BizSuccess $bn "getBackTaskNode"
        $nodes = @($bn.data)
        Assert-True ($nodes.Count -gt 0) "getBackTaskNode returned empty"
        $backCode = [string]$nodes[0].nodeCode

        $backBody = @{
            taskId       = $taskIdLong
            nodeCode     = $backCode
            message      = "rpm_phase2_e2e_workflow_http reject"
            messageType  = @("1")
            variables    = @{}
        }
        Write-Step ("POST " + $BaseUrl + "/workflow/task/backProcess")
        $br = Invoke-JsonPostWithHeaders ($BaseUrl + "/workflow/task/backProcess") $taskHeaders $backBody
        Assert-BizSuccess $br "backProcess"

        $verify = Invoke-JsonGet ($BaseUrl + "/rpm/project/statusRequest/" + $rid) $submitterHeaders
        Assert-BizSuccess $verify "statusRequest verify(reject)"
        $rs = [string](OrDefault $verify.data.requestStatus "")
        Assert-True ($rs -eq "REJECTED") ("expected REJECTED, got " + $rs)
        Write-Host "  PASS: S2-E2E-02 reject" -ForegroundColor Green
    }

    if ($Cancel.IsPresent) {
        $stamp = "CA-" + [DateTime]::UtcNow.ToString("yyyyMMddHHmmssfff")
        Submit-StatusRequest $submitterHeaders $resolvedProjectId $stamp
        $rid = Get-LatestRequestId $submitterHeaders $resolvedProjectId $stamp
        $null = Wait-FlowInstanceId $submitterHeaders $rid
        $biz = [string]$rid

        $cancelBody = @{
            businessId = $biz
            message    = "rpm_phase2_e2e_workflow_http cancel"
        }
        Write-Step ("PUT " + $BaseUrl + "/workflow/instance/cancelProcessApply (businessId=" + $biz + ")")
        $cr = Invoke-JsonPutWithHeaders ($BaseUrl + "/workflow/instance/cancelProcessApply") $submitterHeaders $cancelBody
        Assert-BizSuccess $cr "cancelProcessApply"

        $verify = Invoke-JsonGet ($BaseUrl + "/rpm/project/statusRequest/" + $rid) $submitterHeaders
        Assert-BizSuccess $verify "statusRequest verify(cancel)"
        $rs = [string](OrDefault $verify.data.requestStatus "")
        Assert-True ($rs -eq "REJECTED") ("cancel maps to handler REJECTED; got " + $rs)
        Write-Host "  PASS: S2-E2E-03 cancel/revoke" -ForegroundColor Green
    }

    if ($Approve.IsPresent) {
        $detailBefore = Invoke-JsonGet ($BaseUrl + "/rpm/project/" + $resolvedProjectId) $submitterHeaders
        Assert-BizSuccess $detailBefore "project detail before approve"
        $ps0 = [string](OrDefault $detailBefore.data.projectStatus "")
        Assert-True ($ps0 -eq "IN_PROGRESS") ("-Approve expects project IN_PROGRESS; current=" + $ps0 + ". Use another -ProjectId or transition back first.")

        $stamp = "AP-" + [DateTime]::UtcNow.ToString("yyyyMMddHHmmssfff")
        Submit-StatusRequest $submitterHeaders $resolvedProjectId $stamp
        $rid = Get-LatestRequestId $submitterHeaders $resolvedProjectId $stamp
        $null = Wait-FlowInstanceId $submitterHeaders $rid
        $biz = [string]$rid
        Complete-DraftSubmit-IfNeeded $submitterHeaders $monitorHeaders $biz
        $taskHeaders = $taskHeadersBase
        $taskRow = Find-WaitTask $taskHeaders $biz
        $taskIdLong = [long]$taskRow.id

        $completeBody = @{
            taskId        = $taskIdLong
            message       = "rpm_phase2_e2e_workflow_http approve"
            messageType   = @("1")
            variables     = @{ ignore = $true }
            assigneeMap   = @{}
            flowCopyList  = @()
        }
        Write-Step ("POST " + $BaseUrl + "/workflow/task/completeTask")
        $ar = Invoke-JsonPostWithHeaders ($BaseUrl + "/workflow/task/completeTask") $taskHeaders $completeBody
        Assert-BizSuccess $ar "completeTask"

        $verify = Invoke-JsonGet ($BaseUrl + "/rpm/project/statusRequest/" + $rid) $submitterHeaders
        Assert-BizSuccess $verify "statusRequest verify(approve)"
        $rs = [string](OrDefault $verify.data.requestStatus "")
        Assert-True ($rs -eq "APPROVED") ("expected APPROVED, got " + $rs)

        $detailAfter = Invoke-JsonGet ($BaseUrl + "/rpm/project/" + $resolvedProjectId) $submitterHeaders
        Assert-BizSuccess $detailAfter "project detail after approve"
        $ps1 = [string](OrDefault $detailAfter.data.projectStatus "")
        Assert-True ($ps1 -eq "SUSPENDED") ("expected project SUSPENDED after approve; got " + $ps1)
        Write-Host "  PASS: S2-E2E-01 approve (project now SUSPENDED — re-run -Approve needs IN_PROGRESS project)" -ForegroundColor Green
    }

    Write-Step "Done. exit 0."
    exit 0
} catch {
    Write-Host ("  FATAL: " + $_.Exception.Message) -ForegroundColor Red
    exit 1
}
