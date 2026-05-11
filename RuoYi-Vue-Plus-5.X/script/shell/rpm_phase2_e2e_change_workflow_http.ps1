# Phase 2 linkage (writable): HTTP E2E for rpm_project_change — 驳回 / 撤销 / 通过（字段变更）
# Complements rpm_phase2_e2e_workflow_http.ps1 (status request). See docs/rpm_lifecycle_acceptance.md §7.5.1
#
# Submitter rules: leader / createBy / rpm_manager / rpm_admin / super-admin (same as RpmProjectChangeServiceImpl).
# -TaskUsername/-TaskPassword：admin_approve 为 role:2003，默认 rpm_admin；与状态申请脚本一致。
# -MonitorUsername/-MonitorPassword: workflow:task:monitor (pageByAllTaskWait); default rpm_admin, password defaults to -Password.
#
# Default: -Reject + -Cancel (no project field mutation). -Approve updates project progressPlan to a unique marker.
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
    Write-Host "[rpm_phase2_change] DryRun: no HTTP. Reject=$Reject Cancel=$Cancel Approve=$Approve" -ForegroundColor Cyan
    Write-Host "  Monitor: -MonitorUsername / -MonitorPassword (default rpm_admin)" -ForegroundColor Gray
    Write-Host "  Flow: POST /rpm/project/changeRequest (targetProgressPlan unique, startWorkflow=true)" -ForegroundColor Gray
    Write-Host "  Requires: flow rpm_project_change published; rpm:changeReq:add + workflow perms" -ForegroundColor Gray
    Write-Host "[rpm_phase2_change] Done. exit 0 (DryRun)." -ForegroundColor Cyan
    exit 0
}

function Write-Step([string] $msg) {
    Write-Host "[rpm_phase2_change] $msg" -ForegroundColor Cyan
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

function Submit-ChangeRequest([hashtable] $headers, [string] $projectId, [string] $stamp, [string] $planMarker) {
    $body = @{
        projectId          = [long]$projectId
        changeContent      = ("rpm_phase2_e2e_change_workflow_http " + $stamp)
        targetProgressPlan = $planMarker
        startWorkflow      = $true
    }
    Write-Step ("POST " + $BaseUrl + "/rpm/project/changeRequest (stamp=" + $stamp + ")")
    $resp = Invoke-JsonPostWithHeaders ($BaseUrl + "/rpm/project/changeRequest") $headers $body
    Assert-BizSuccess $resp "changeRequest submit"
}

function Get-LatestChangeId([hashtable] $headers, [string] $projectId, [string] $stamp) {
    $listUri = $BaseUrl + "/rpm/project/changeRequest/list?projectId=" + [uri]::EscapeDataString($projectId) + "&pageNum=1&pageSize=20"
    $listResp = Invoke-JsonGet $listUri $headers
    Assert-BizSuccess $listResp "changeRequest list"
    foreach ($row in @($listResp.rows)) {
        $cc = [string](OrDefault $row.changeContent "")
        $st = [string](OrDefault $row.changeStatus "")
        if ($cc.Contains($stamp) -and $st -eq "APPROVING") {
            return [long]$row.changeId
        }
    }
    throw ("Could not find APPROVING change request with stamp in changeContent. stamp=" + $stamp)
}

function Wait-FlowInstanceId-Change([hashtable] $headers, [long] $changeId) {
    $deadline = [DateTime]::UtcNow.AddSeconds($TaskPollSeconds)
    while ([DateTime]::UtcNow -lt $deadline) {
        $one = Invoke-JsonGet ($BaseUrl + "/rpm/project/changeRequest/" + $changeId) $headers
        Assert-BizSuccess $one "changeRequest getInfo"
        $data = $one.data
        if ($null -ne $data -and $null -ne $data.flowInstanceId) {
            $fid = $data.flowInstanceId
            if ($fid -gt 0) { return [long]$fid }
        }
        Start-Sleep -Seconds 1
    }
    throw ("flowInstanceId still empty after " + $TaskPollSeconds + "s for changeId=" + $changeId + " — publish rpm_project_change?")
}

function Find-WaitTask-Change([hashtable] $taskHeaders, [string] $businessIdStr) {
    $uri = $BaseUrl + "/workflow/task/pageByTaskWait?pageNum=1&pageSize=30&flowCode=" + [uri]::EscapeDataString("rpm_project_change")
    $deadline = [DateTime]::UtcNow.AddSeconds($TaskPollSeconds)
    while ([DateTime]::UtcNow -lt $deadline) {
        $resp = Invoke-JsonGet $uri $taskHeaders
        Assert-BizSuccess $resp "pageByTaskWait(change)"
        foreach ($r in @($resp.rows)) {
            if ([string]$r.businessId -eq $businessIdStr) {
                return $r
            }
        }
        Start-Sleep -Seconds 1
    }
    throw ("No todo for flowCode=rpm_project_change businessId=" + $businessIdStr + ". Use -TaskUsername or fix flow assignee.")
}

function Complete-DraftSubmit-IfNeeded-Change([hashtable] $submitterHeaders, [hashtable] $monitorHeaders, [string] $businessIdStr) {
    $flowCode = "rpm_project_change"
    $uriAll = $BaseUrl + "/workflow/task/pageByAllTaskWait?pageNum=1&pageSize=30&flowCode=" + [uri]::EscapeDataString($flowCode)
    $deadline = [DateTime]::UtcNow.AddSeconds($TaskPollSeconds)
    while ([DateTime]::UtcNow -lt $deadline) {
        $resp = Invoke-JsonGet $uriAll $monitorHeaders
        Assert-BizSuccess $resp "pageByAllTaskWait(change draft-check)"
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
                message       = "rpm_phase2_e2e_change advance draft submit"
                messageType   = @("1")
                variables     = @{ ignore = $true }
                assigneeMap   = @{}
                flowCopyList  = @()
            }
            Write-Step ("POST /workflow/task/completeTask (draft->waiting) taskId=" + $taskIdLong)
            $ar = Invoke-JsonPostWithHeaders ($BaseUrl + "/workflow/task/completeTask") $submitterHeaders $completeBody
            Assert-BizSuccess $ar "completeTask(change draft)"
            Start-Sleep -Seconds 1
            continue
        }
        throw ("Unexpected flowStatus=" + $fs + " businessId=" + $businessIdStr)
    }
    throw ("Timeout: could not reach waiting task for change businessId=" + $businessIdStr)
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
    $resolvedProjectId = Resolve-ProjectId $submitterHeaders
    if ([string]::IsNullOrWhiteSpace($resolvedProjectId)) {
        $hint = "No IN_PROGRESS formal project; pass -ProjectId."
        if ($AllowSkipIfNoInProgressProject) {
            Write-Host ("  WARN: " + $hint + " Skip change E2E.") -ForegroundColor Yellow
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
        $planMarker = "phase2-change-" + $stamp
        Submit-ChangeRequest $submitterHeaders $resolvedProjectId $stamp $planMarker
        $cid = Get-LatestChangeId $submitterHeaders $resolvedProjectId $stamp
        $null = Wait-FlowInstanceId-Change $submitterHeaders $cid
        $biz = [string]$cid
        Complete-DraftSubmit-IfNeeded-Change $submitterHeaders $monitorHeaders $biz
        $taskRow = Find-WaitTask-Change $taskHeadersBase $biz
        $nodeCode = [string]$taskRow.nodeCode
        $taskIdLong = [long]$taskRow.id

        $backNodesUri = $BaseUrl + "/workflow/task/getBackTaskNode/" + $taskIdLong + "/" + [uri]::EscapeDataString($nodeCode)
        Write-Step ("GET " + $backNodesUri)
        $bn = Invoke-JsonGet $backNodesUri $taskHeadersBase
        Assert-BizSuccess $bn "getBackTaskNode"
        $nodes = @($bn.data)
        Assert-True ($nodes.Count -gt 0) "getBackTaskNode empty"
        $backCode = [string]$nodes[0].nodeCode

        $backBody = @{
            taskId      = $taskIdLong
            nodeCode    = $backCode
            message     = "rpm_phase2_e2e_change reject"
            messageType = @("1")
            variables   = @{}
        }
        Write-Step ("POST " + $BaseUrl + "/workflow/task/backProcess")
        $br = Invoke-JsonPostWithHeaders ($BaseUrl + "/workflow/task/backProcess") $taskHeadersBase $backBody
        Assert-BizSuccess $br "backProcess"

        $verify = Invoke-JsonGet ($BaseUrl + "/rpm/project/changeRequest/" + $cid) $submitterHeaders
        Assert-BizSuccess $verify "change verify(reject)"
        $cs = [string](OrDefault $verify.data.changeStatus "")
        Assert-True ($cs -eq "REJECTED") ("expected REJECTED, got " + $cs)
        Write-Host "  PASS: field-change reject" -ForegroundColor Green
    }

    if ($Cancel.IsPresent) {
        $stamp = "CA-" + [DateTime]::UtcNow.ToString("yyyyMMddHHmmssfff")
        $planMarker = "phase2-change-" + $stamp
        Submit-ChangeRequest $submitterHeaders $resolvedProjectId $stamp $planMarker
        $cid = Get-LatestChangeId $submitterHeaders $resolvedProjectId $stamp
        $null = Wait-FlowInstanceId-Change $submitterHeaders $cid
        $biz = [string]$cid

        $cancelBody = @{
            businessId = $biz
            message    = "rpm_phase2_e2e_change cancel"
        }
        Write-Step ("PUT " + $BaseUrl + "/workflow/instance/cancelProcessApply (businessId=" + $biz + ")")
        $cr = Invoke-JsonPutWithHeaders ($BaseUrl + "/workflow/instance/cancelProcessApply") $submitterHeaders $cancelBody
        Assert-BizSuccess $cr "cancelProcessApply"

        $verify = Invoke-JsonGet ($BaseUrl + "/rpm/project/changeRequest/" + $cid) $submitterHeaders
        Assert-BizSuccess $verify "change verify(cancel)"
        $cs = [string](OrDefault $verify.data.changeStatus "")
        Assert-True ($cs -eq "REJECTED") ("cancel -> REJECTED expected, got " + $cs)
        Write-Host "  PASS: field-change cancel" -ForegroundColor Green
    }

    if ($Approve.IsPresent) {
        $stamp = "AP-" + [DateTime]::UtcNow.ToString("yyyyMMddHHmmssfff")
        $planMarker = "phase2-change-APPROVED-" + $stamp
        Submit-ChangeRequest $submitterHeaders $resolvedProjectId $stamp $planMarker
        $cid = Get-LatestChangeId $submitterHeaders $resolvedProjectId $stamp
        $null = Wait-FlowInstanceId-Change $submitterHeaders $cid
        $biz = [string]$cid
        Complete-DraftSubmit-IfNeeded-Change $submitterHeaders $monitorHeaders $biz
        $taskRow = Find-WaitTask-Change $taskHeadersBase $biz
        $taskIdLong = [long]$taskRow.id

        $completeBody = @{
            taskId       = $taskIdLong
            message      = "rpm_phase2_e2e_change approve"
            messageType  = @("1")
            variables    = @{ ignore = $true }
            assigneeMap  = @{}
            flowCopyList = @()
        }
        Write-Step ("POST " + $BaseUrl + "/workflow/task/completeTask")
        $ar = Invoke-JsonPostWithHeaders ($BaseUrl + "/workflow/task/completeTask") $taskHeadersBase $completeBody
        Assert-BizSuccess $ar "completeTask"

        $verify = Invoke-JsonGet ($BaseUrl + "/rpm/project/changeRequest/" + $cid) $submitterHeaders
        Assert-BizSuccess $verify "change verify(approve)"
        $cs = [string](OrDefault $verify.data.changeStatus "")
        Assert-True ($cs -eq "APPROVED") ("expected APPROVED, got " + $cs)

        $proj = Invoke-JsonGet ($BaseUrl + "/rpm/project/" + $resolvedProjectId) $submitterHeaders
        Assert-BizSuccess $proj "project detail after change approve"
        $pp = [string](OrDefault $proj.data.progressPlan "")
        Assert-True ($pp.Contains($planMarker)) ("progressPlan should contain marker; got len=" + $pp.Length)
        Write-Host "  PASS: field-change approve (progressPlan updated)" -ForegroundColor Green
    }

    Write-Step "Done. exit 0."
    exit 0
} catch {
    Write-Host ("  FATAL: " + $_.Exception.Message) -ForegroundColor Red
    exit 1
}
