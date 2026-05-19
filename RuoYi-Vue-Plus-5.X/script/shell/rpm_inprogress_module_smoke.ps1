# 子任务 B：在研模块（里程碑 / 预算执行 / 成果登记）列表接口冒烟
# 依赖：后端已启、GET /auth/code 200、验证码关闭；登录返回 data.access_token（下划线）
param(
    [string] $BaseUrl = 'http://127.0.0.1:8080',
    [string] $ClientId = 'e5cd7e4891bf95d1d19206ce24a7b32e',
    [long] $ProjectId = 400003,
    [switch] $IncludeBudgetItemCrud,
    [switch] $IncludeBudgetExecutionValidation,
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
        "/rpm/project/achievement/list?projectId=$ProjectId&pageNum=1&pageSize=5"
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
    $budgetList = Invoke-RestMethod -Uri "$BaseUrl/rpm/project/budget/list?projectId=$ProjectId&pageNum=1&pageSize=5" -Headers $h -TimeoutSec 30
    if ($budgetList.code -ne 200 -or -not $budgetList.rows -or $budgetList.rows.Count -lt 1) {
        Write-Host "FAIL budget list for projectId=$ProjectId code=$($budgetList.code)" -ForegroundColor Red
        exit 1
    }
    $budgetId = [long]$budgetList.rows[0].budgetId
    Write-Host "  budgetId=$budgetId"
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

if ($fail -gt 0) { exit 1 }
Write-Host "`n[rpm_inprogress_module_smoke] all OK" -ForegroundColor Green
exit 0
