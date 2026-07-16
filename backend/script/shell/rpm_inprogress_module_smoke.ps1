# 子任务 B：在研模块（里程碑 / 预算执行 / 成果 / 月度阶段填报）列表接口冒烟
# 依赖：后端已启、GET /auth/code 200、验证码关闭；登录返回 data.access_token（下划线）
param(
    [string] $BaseUrl = 'http://127.0.0.1:8080',
    [string] $ClientId = 'e5cd7e4891bf95d1d19206ce24a7b32e',
    [long] $ProjectId = 400003,
    [switch] $IncludeBudgetItemCrud,
    [switch] $IncludeBudgetExecutionValidation,
    [switch] $IncludeInProgressValidation,
    [switch] $IncludeMessageValidation,
    [switch] $IncludeBudgetVersionValidation,
    [switch] $IncludeBudgetHrSyncValidation,
    [string[][]] $Accounts = @(
        @('admin', '123456'),
        @('rpm_specialist', '123456'),
        @('rpm_manager', '123456'),
        @('rpm_admin', '123456')
    )
)

$ErrorActionPreference = 'Stop'
$fail = 0
$script:RpmHttpUserAgent = 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36'

function ConvertTo-JsonArray([object[]]$Items, [int]$Depth = 4) {
    if ($null -eq $Items -or $Items.Count -eq 0) { return '[]' }
    if ($Items.Count -eq 1) {
        return '[' + (ConvertTo-Json $Items[0] -Compress -Depth $Depth) + ']'
    }
    return ConvertTo-Json $Items -Compress -Depth $Depth
}

function Get-AccessToken([string]$u, [string]$p) {
    $b = @{ clientId = $ClientId; grantType = 'password'; tenantId = '000000'; username = $u; password = $p } | ConvertTo-Json -Compress
    $r = Invoke-RestMethod -Uri "$BaseUrl/auth/login" -Method Post -Headers @{ 'User-Agent' = $script:RpmHttpUserAgent } -ContentType 'application/json;charset=UTF-8' -Body $b -TimeoutSec 20
    if ($r.code -ne 200) { throw "login $u failed code=$($r.code) msg=$($r.msg)" }
    return [string]$r.data.access_token
}

foreach ($pair in $Accounts) {
    $u = $pair[0]; $p = $pair[1]
    Write-Host "`n=== $u ===" -ForegroundColor Cyan
    try {
        $tok = Get-AccessToken $u $p
    } catch {
        Write-Host "SKIP: $_" -ForegroundColor Yellow
        continue
    }
    $h = @{ Authorization = "Bearer $tok"; clientid = $ClientId; 'User-Agent' = $script:RpmHttpUserAgent }
    $uris = @(
        "/rpm/project/milestone/list?projectId=$ProjectId&pageNum=1&pageSize=5",
        "/rpm/project/budgetExecution/list?projectId=$ProjectId&pageNum=1&pageSize=5",
        "/rpm/project/achievement/list?projectId=$ProjectId&pageNum=1&pageSize=5",
        "/rpm/project/periodRecord/list?projectId=$ProjectId&pageNum=1&pageSize=5",
        "/rpm/project/file/list?projectId=$ProjectId&pageNum=1&pageSize=5"
    )
    foreach ($path in $uris) {
        $resp = Invoke-RestMethod -Uri ($BaseUrl + $path) -Headers $h -TimeoutSec 30
        if ($resp.code -ne 200) {
            Write-Host "FAIL $path code=$($resp.code)" -ForegroundColor Red
            $fail++
        } else {
            Write-Host "OK $path total=$($resp.total)"
        }
    }
}

if ($IncludeBudgetItemCrud) {
    Write-Host "`n=== budget/item CRUD (admin, applyTable + POST leaf) ===" -ForegroundColor Cyan
    try {
        $tok = Get-AccessToken 'admin' '123456'
    } catch {
        Write-Host "FAIL budget/item login: $_" -ForegroundColor Red
        exit 1
    }
    $h = @{ Authorization = "Bearer $tok"; clientid = $ClientId; 'User-Agent' = $script:RpmHttpUserAgent }
    $budgetList = Invoke-RestMethod -Uri "$BaseUrl/rpm/project/budget/list?projectId=$ProjectId&pageNum=1&pageSize=20" -Headers $h -TimeoutSec 30
    if ($budgetList.code -ne 200 -or -not $budgetList.rows -or @($budgetList.rows).Count -lt 1) {
        Write-Host "FAIL budget list for projectId=$ProjectId code=$($budgetList.code)" -ForegroundColor Red
        exit 1
    }
    $rows = @($budgetList.rows)
    $draftRow = $rows | Where-Object { $_.budgetStatus -eq '0' } | Select-Object -First 1
    $budgetId = $null
    if ($draftRow) {
        $budgetId = [long]$draftRow.budgetId
        Write-Host "  reuse draft budgetId=$budgetId"
    } else {
        $lockedRow = $rows | Where-Object { $_.budgetStatus -eq '2' } | Sort-Object { [int]$_.versionNo } -Descending | Select-Object -First 1
        if ($lockedRow) {
            $revResp = Invoke-RestMethod -Uri "$BaseUrl/rpm/project/budget/$($lockedRow.budgetId)/revise" -Method Post -Headers $h -TimeoutSec 30
            if ($revResp.code -ne 200 -or -not $revResp.data) {
                Write-Host "FAIL POST budget/revise for item CRUD code=$($revResp.code) msg=$($revResp.msg)" -ForegroundColor Red
                exit 1
            }
            $budgetId = [long]$revResp.data
            Write-Host "  revised draft budgetId=$budgetId from locked=$($lockedRow.budgetId)"
        } else {
            $stampCreate = Get-Date -Format 'yyyyMMddHHmmss'
            $createBody = @{ projectId = $ProjectId; budgetName = "smoke-item-$stampCreate" } | ConvertTo-Json -Compress
            $createResp = Invoke-RestMethod -Uri "$BaseUrl/rpm/project/budget" -Method Post -Headers $h -ContentType 'application/json;charset=UTF-8' -Body $createBody -TimeoutSec 30
            if ($createResp.code -ne 200) {
                Write-Host "FAIL POST budget for item CRUD code=$($createResp.code) msg=$($createResp.msg)" -ForegroundColor Red
                exit 1
            }
            $list2 = Invoke-RestMethod -Uri "$BaseUrl/rpm/project/budget/list?projectId=$ProjectId&pageNum=1&pageSize=20" -Headers $h -TimeoutSec 30
            $draftRow2 = @($list2.rows) | Where-Object { $_.budgetName -eq "smoke-item-$stampCreate" } | Select-Object -First 1
            if (-not $draftRow2) {
                Write-Host "FAIL could not resolve draft budget after create for item CRUD" -ForegroundColor Red
                exit 1
            }
            $budgetId = [long]$draftRow2.budgetId
            Write-Host "  created draft budgetId=$budgetId"
        }
    }
    $stamp = Get-Date -Format 'yyyyMMddHHmmss'
    $applyBody = @{
        budgetId = $budgetId
        items    = @(
            @{
                subjectCode = 'D02'
                subjectName = "smoke-$stamp"
                amount      = 123.45
                sortOrder   = 2
                remark      = 'rpm_inprogress_module_smoke'
            }
        )
    } | ConvertTo-Json -Depth 5 -Compress
    $applyResp = Invoke-RestMethod -Uri "$BaseUrl/rpm/project/budget/item/applyTable" -Method Put -Headers $h -ContentType 'application/json;charset=UTF-8' -Body $applyBody -TimeoutSec 30
    if ($applyResp.code -ne 200) {
        Write-Host "FAIL PUT applyTable code=$($applyResp.code) msg=$($applyResp.msg)" -ForegroundColor Red
        exit 1
    }
    Write-Host "OK PUT applyTable"
    $postBody = @{
        budgetId    = $budgetId
        subjectCode = 'D03'
        subjectName = "post-smoke-$stamp"
        amount      = 50
        sortOrder   = 3
        remark      = 'rpm_inprogress_module_smoke'
    } | ConvertTo-Json -Compress
    $postResp = Invoke-RestMethod -Uri "$BaseUrl/rpm/project/budget/item" -Method Post -Headers $h -ContentType 'application/json;charset=UTF-8' -Body $postBody -TimeoutSec 30
    if ($postResp.code -ne 200) {
        Write-Host "FAIL POST budget/item code=$($postResp.code) msg=$($postResp.msg)" -ForegroundColor Red
        exit 1
    }
    Write-Host "OK POST budget/item (leaf subjectCode=D03)"
    $parentBody = @{
        budgetId    = $budgetId
        subjectCode = 'D01'
        subjectName = "parent-smoke-$stamp"
        amount      = 100
    } | ConvertTo-Json -Compress
    $parentResp = Invoke-RestMethod -Uri "$BaseUrl/rpm/project/budget/item" -Method Post -Headers $h -ContentType "application/json;charset=UTF-8" -Body $parentBody -TimeoutSec 30
    if ($parentResp.code -ne 520201) {
        Write-Host "FAIL POST parent budget/item expected code=520201 got=$($parentResp.code)" -ForegroundColor Red
        exit 1
    }
    Write-Host "OK POST parent budget/item rejected code=520201"
    $itemList = Invoke-RestMethod -Uri "$BaseUrl/rpm/project/budget/item/list?budgetId=$budgetId&pageNum=1&pageSize=50" -Headers $h -TimeoutSec 30
    if ($itemList.code -ne 200) {
        Write-Host "FAIL budget/item list code=$($itemList.code)" -ForegroundColor Red
        exit 1
    }
    Write-Host "OK GET budget/item/list total=$($itemList.total)"
}

if ($IncludeBudgetExecutionValidation) {
    Write-Host "`n=== budgetExecution validation (admin, amount<=0 -> 520212) ===" -ForegroundColor Cyan
    try {
        $tok = Get-AccessToken 'admin' '123456'
    } catch {
        Write-Host "FAIL budgetExecution login: $_" -ForegroundColor Red
        exit 1
    }
    $h = @{ Authorization = "Bearer $tok"; clientid = $ClientId; 'User-Agent' = $script:RpmHttpUserAgent }
    $today = Get-Date -Format 'yyyy-MM-dd'
    $execBody = @{
        projectId = $ProjectId
        amount    = 0
        occurDate = $today
    } | ConvertTo-Json -Compress
    $execResp = Invoke-RestMethod -Uri "$BaseUrl/rpm/project/budgetExecution" -Method Post -Headers $h -ContentType 'application/json;charset=UTF-8' -Body $execBody -TimeoutSec 30
    if ($execResp.code -ne 520212) {
        Write-Host "FAIL POST budgetExecution zero amount expected code=520212 got=$($execResp.code) msg=$($execResp.msg)" -ForegroundColor Red
        exit 1
    }
    Write-Host "OK POST budgetExecution zero amount rejected code=520212"
}

if ($IncludeInProgressValidation) {
    Write-Host "`n=== in-progress validation (milestone 520304, achievement 520405, periodRecord 520506, projectFile 520603, lifecycle 520810, applyConfig 520901, approval 520118) ===" -ForegroundColor Cyan
    try {
        $tok = Get-AccessToken 'admin' '123456'
    } catch {
        Write-Host "FAIL in-progress validation login: $_" -ForegroundColor Red
        exit 1
    }
    $h = @{ Authorization = "Bearer $tok"; clientid = $ClientId; 'User-Agent' = $script:RpmHttpUserAgent }
    $stamp = Get-Date -Format 'yyyyMMddHHmmss'
    $msBody = @{
        projectId       = $ProjectId
        milestoneName   = "smoke-ms-$stamp"
        milestoneStatus = '9'
    } | ConvertTo-Json -Compress
    $msResp = Invoke-RestMethod -Uri "$BaseUrl/rpm/project/milestone" -Method Post -Headers $h -ContentType 'application/json;charset=UTF-8' -Body $msBody -TimeoutSec 30
    if ($msResp.code -ne 520304) {
        Write-Host "FAIL POST milestone invalid status expected code=520304 got=$($msResp.code) msg=$($msResp.msg)" -ForegroundColor Red
        exit 1
    }
    Write-Host "OK POST milestone invalid status rejected code=520304"
    $achvBody = @{
        projectId = $ProjectId
        achvType  = 'INVALID'
        achvTitle = "smoke-achv-$stamp"
    } | ConvertTo-Json -Compress
    $achvResp = Invoke-RestMethod -Uri "$BaseUrl/rpm/project/achievement" -Method Post -Headers $h -ContentType 'application/json;charset=UTF-8' -Body $achvBody -TimeoutSec 30
    if ($achvResp.code -ne 520405) {
        Write-Host "FAIL POST achievement invalid type expected code=520405 got=$($achvResp.code) msg=$($achvResp.msg)" -ForegroundColor Red
        exit 1
    }
    Write-Host "OK POST achievement invalid type rejected code=520405"
    $prBody = @{
        projectId  = $ProjectId
        recordMode = 'INVALID'
    } | ConvertTo-Json -Compress
    $prResp = Invoke-RestMethod -Uri "$BaseUrl/rpm/project/periodRecord" -Method Post -Headers $h -ContentType 'application/json;charset=UTF-8' -Body $prBody -TimeoutSec 30
    if ($prResp.code -ne 520506) {
        Write-Host "FAIL POST periodRecord invalid mode expected code=520506 got=$($prResp.code) msg=$($prResp.msg)" -ForegroundColor Red
        exit 1
    }
    Write-Host "OK POST periodRecord invalid mode rejected code=520506"
    $pfBody = @{
        projectId  = $ProjectId
        docTypeId  = 999999999
        ossId      = 1
    } | ConvertTo-Json -Compress
    $pfResp = Invoke-RestMethod -Uri "$BaseUrl/rpm/project/file" -Method Post -Headers $h -ContentType 'application/json;charset=UTF-8' -Body $pfBody -TimeoutSec 30
    if ($pfResp.code -ne 520603) {
        Write-Host "FAIL POST projectFile invalid docType expected code=520603 got=$($pfResp.code) msg=$($pfResp.msg)" -ForegroundColor Red
        exit 1
    }
    Write-Host "OK POST projectFile invalid docType rejected code=520603"
    $preResp = Invoke-RestMethod -Uri "$BaseUrl/rpm/project/submit/pre/$ProjectId" -Method Put -Headers $h -TimeoutSec 30
    if ($preResp.code -ne 520810) {
        Write-Host "FAIL PUT submit/pre non-draft expected code=520810 got=$($preResp.code) msg=$($preResp.msg)" -ForegroundColor Red
        exit 1
    }
    Write-Host "OK PUT submit/pre non-draft rejected code=520810"
    $planResp = Invoke-RestMethod -Uri "$BaseUrl/rpm/apply/plan/publish/999999999" -Method Put -Headers $h -TimeoutSec 30
    if ($planResp.code -ne 520901) {
        Write-Host "FAIL PUT apply/plan/publish missing plan expected code=520901 got=$($planResp.code) msg=$($planResp.msg)" -ForegroundColor Red
        exit 1
    }
    Write-Host "OK PUT apply/plan/publish missing plan rejected code=520901"
    $apprResp = Invoke-RestMethod -Uri "$BaseUrl/rpm/approval/manage/list?applyStatusEq=3&pageNum=1&pageSize=5" -Headers $h -TimeoutSec 30
    if ($apprResp.code -ne 520118) {
        Write-Host "FAIL GET approval/manage invalid applyStatus expected code=520118 got=$($apprResp.code) msg=$($apprResp.msg)" -ForegroundColor Red
        exit 1
    }
    Write-Host "OK GET approval/manage invalid applyStatus rejected code=520118"
}

if ($IncludeMessageValidation) {
    Write-Host "`n=== message channel validation (admin, status + test dispatch) ===" -ForegroundColor Cyan
    try {
        $tok = Get-AccessToken 'admin' '123456'
    } catch {
        Write-Host "FAIL message validation login: $_" -ForegroundColor Red
        exit 1
    }
    $h = @{ Authorization = "Bearer $tok"; clientid = $ClientId; 'User-Agent' = $script:RpmHttpUserAgent }
    $statusResp = Invoke-RestMethod -Uri "$BaseUrl/rpm/message/channel/status" -Headers $h -TimeoutSec 30
    if ($statusResp.code -ne 200) {
        Write-Host "FAIL GET message/channel/status code=$($statusResp.code) msg=$($statusResp.msg)" -ForegroundColor Red
        exit 1
    }
    $channels = @($statusResp.data)
    if ($channels.Count -lt 3) {
        Write-Host "FAIL GET message/channel/status expected >=3 channels got=$($channels.Count)" -ForegroundColor Red
        exit 1
    }
    $sseRow = $channels | Where-Object { $_.channel -eq 'SSE' } | Select-Object -First 1
    if (-not $sseRow -or -not $sseRow.configured) {
        Write-Host "FAIL SSE channel not configured in period-remind channels" -ForegroundColor Red
        exit 1
    }
    Write-Host "OK GET message/channel/status count=$($channels.Count) SSE.configured=$($sseRow.configured)"
    $testResp = Invoke-RestMethod -Uri "$BaseUrl/rpm/message/periodRemind/test" -Method Post -Headers $h -TimeoutSec 30
    if ($testResp.code -ne 200) {
        Write-Host "FAIL POST message/periodRemind/test code=$($testResp.code) msg=$($testResp.msg)" -ForegroundColor Red
        exit 1
    }
    $results = @($testResp.data)
    $successCount = @($results | Where-Object { $_.success -eq $true }).Count
    if ($successCount -lt 1) {
        Write-Host "FAIL POST message/periodRemind/test expected >=1 success got=$successCount" -ForegroundColor Red
        exit 1
    }
    Write-Host "OK POST message/periodRemind/test successChannels=$successCount total=$($results.Count)"
}

if ($IncludeBudgetVersionValidation) {
    Write-Host "`n=== budget version validation (admin, submit/lock/revise + 520240) ===" -ForegroundColor Cyan
    try {
        $tok = Get-AccessToken 'admin' '123456'
    } catch {
        Write-Host "FAIL budget version validation login: $_" -ForegroundColor Red
        exit 1
    }
    $h = @{ Authorization = "Bearer $tok"; clientid = $ClientId; 'User-Agent' = $script:RpmHttpUserAgent }
    $stamp = Get-Date -Format 'yyyyMMddHHmmss'
    $listResp = Invoke-RestMethod -Uri "$BaseUrl/rpm/project/budget/list?projectId=$ProjectId&pageNum=1&pageSize=50" -Headers $h -TimeoutSec 30
    if ($listResp.code -ne 200) {
        Write-Host "FAIL GET budget/list code=$($listResp.code)" -ForegroundColor Red
        exit 1
    }
    $rows = @($listResp.rows)
    $draftRow = $rows | Where-Object { $_.budgetStatus -eq '0' } | Select-Object -First 1
    $lockedRow = $rows | Where-Object { $_.budgetStatus -eq '2' } | Sort-Object { [int]$_.versionNo } -Descending | Select-Object -First 1
    $budgetId = $null
    if ($draftRow) {
        $budgetId = [long]$draftRow.budgetId
        Write-Host "OK reuse draft budgetId=$budgetId version=$($draftRow.versionNo)"
    } elseif ($lockedRow) {
        $revResp = Invoke-RestMethod -Uri "$BaseUrl/rpm/project/budget/$($lockedRow.budgetId)/revise" -Method Post -Headers $h -TimeoutSec 30
        if ($revResp.code -ne 200 -or -not $revResp.data) {
            Write-Host "FAIL POST budget/revise code=$($revResp.code) msg=$($revResp.msg)" -ForegroundColor Red
            exit 1
        }
        $budgetId = [long]$revResp.data
        Write-Host "OK POST budget/revise from locked=$($lockedRow.budgetId) newDraft=$budgetId"
    } else {
        $createBody = @{
            projectId   = $ProjectId
            budgetName  = "smoke-budver-$stamp"
            budgetStatus = '0'
        } | ConvertTo-Json -Compress
        $createResp = Invoke-RestMethod -Uri "$BaseUrl/rpm/project/budget" -Method Post -Headers $h -ContentType 'application/json;charset=UTF-8' -Body $createBody -TimeoutSec 30
        if ($createResp.code -ne 200) {
            Write-Host "FAIL POST budget smoke create code=$($createResp.code) msg=$($createResp.msg)" -ForegroundColor Red
            exit 1
        }
        $listResp2 = Invoke-RestMethod -Uri "$BaseUrl/rpm/project/budget/list?projectId=$ProjectId&pageNum=1&pageSize=50" -Headers $h -TimeoutSec 30
        $draftRow2 = @($listResp2.rows) | Where-Object { $_.budgetName -eq "smoke-budver-$stamp" } | Select-Object -First 1
        if (-not $draftRow2) {
            Write-Host "FAIL could not resolve smoke budget after create" -ForegroundColor Red
            exit 1
        }
        $budgetId = [long]$draftRow2.budgetId
        Write-Host "OK POST budget smoke create budgetId=$budgetId"
    }
    $itemList = Invoke-RestMethod -Uri "$BaseUrl/rpm/project/budget/item/list?budgetId=$budgetId&pageNum=1&pageSize=5" -Headers $h -TimeoutSec 30
    if ($itemList.code -ne 200) {
        Write-Host "FAIL GET budget/item/list code=$($itemList.code)" -ForegroundColor Red
        exit 1
    }
    if (@($itemList.rows).Count -lt 1) {
        $itemBody = @{
            budgetId     = $budgetId
            subjectCode  = 'D02'
            subjectName  = "smoke-budver-$stamp"
            amount       = 100
            sortOrder    = 1
        } | ConvertTo-Json -Compress
        $itemResp = Invoke-RestMethod -Uri "$BaseUrl/rpm/project/budget/item" -Method Post -Headers $h -ContentType 'application/json;charset=UTF-8' -Body $itemBody -TimeoutSec 30
        if ($itemResp.code -ne 200) {
            Write-Host "FAIL POST budget/item smoke line code=$($itemResp.code) msg=$($itemResp.msg)" -ForegroundColor Red
            exit 1
        }
        Write-Host "OK POST budget/item smoke line"
    }
    $submitResp = Invoke-RestMethod -Uri "$BaseUrl/rpm/project/budget/$budgetId/submit" -Method Post -Headers $h -TimeoutSec 30
    if ($submitResp.code -ne 200) {
        Write-Host "FAIL POST budget/submit code=$($submitResp.code) msg=$($submitResp.msg)" -ForegroundColor Red
        exit 1
    }
    Write-Host "OK POST budget/$budgetId/submit"
    $lockResp = Invoke-RestMethod -Uri "$BaseUrl/rpm/project/budget/$budgetId/lock" -Method Post -Headers $h -TimeoutSec 30
    if ($lockResp.code -ne 200) {
        Write-Host "FAIL POST budget/lock code=$($lockResp.code) msg=$($lockResp.msg)" -ForegroundColor Red
        exit 1
    }
    Write-Host "OK POST budget/$budgetId/lock"
    $badEditBody = @{ budgetId = $budgetId; projectId = $ProjectId; budgetName = "locked-edit-$stamp" } | ConvertTo-Json -Compress
    $badEdit = Invoke-RestMethod -Uri "$BaseUrl/rpm/project/budget" -Method Put -Headers $h -ContentType 'application/json;charset=UTF-8' -Body $badEditBody -TimeoutSec 30
    if ($badEdit.code -ne 520240) {
        Write-Host "FAIL PUT budget locked expected code=520240 got=$($badEdit.code) msg=$($badEdit.msg)" -ForegroundColor Red
        exit 1
    }
    Write-Host "OK PUT budget locked rejected code=520240"
}

if ($IncludeBudgetHrSyncValidation) {
    Write-Host "`n=== budget HR leader sync (admin, status + sync) ===" -ForegroundColor Cyan
    try {
        $tok = Get-AccessToken 'admin' '123456'
    } catch {
        Write-Host "FAIL budget HR sync login: $_" -ForegroundColor Red
        exit 1
    }
    $h = @{ Authorization = "Bearer $tok"; clientid = $ClientId; 'User-Agent' = $script:RpmHttpUserAgent }
    $statusResp = Invoke-RestMethod -Uri "$BaseUrl/rpm/project/budget/hrLeader/status?projectId=$ProjectId" -Headers $h -TimeoutSec 30
    if ($statusResp.code -ne 200 -or -not $statusResp.data) {
        Write-Host "FAIL GET budget/hrLeader/status code=$($statusResp.code)" -ForegroundColor Red
        exit 1
    }
    Write-Host "OK GET budget/hrLeader/status provider=$($statusResp.data.providerType) matched=$($statusResp.data.leaderMatched)"
    $syncResp = Invoke-RestMethod -Uri "$BaseUrl/rpm/project/budget/hrLeader/sync?projectId=$ProjectId" -Method Post -Headers $h -TimeoutSec 30
    if ($syncResp.code -ne 200) {
        Write-Host "FAIL POST budget/hrLeader/sync code=$($syncResp.code) msg=$($syncResp.msg)" -ForegroundColor Red
        exit 1
    }
    Write-Host "OK POST budget/hrLeader/sync synced=$($syncResp.data.synced)"
}

if ($fail -gt 0) { exit 1 }
Write-Host "`n[rpm_inprogress_module_smoke] all OK" -ForegroundColor Green
exit 0
