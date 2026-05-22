# 生命周期只读链路冒烟（辅助验收步骤 9：过程追溯 / 结题归档 / 变更履历查询）
param(
    [string] $BaseUrl = 'http://127.0.0.1:8080',
    [string] $ClientId = 'e5cd7e4891bf95d1d19206ce24a7b32e',
    [string] $Username = 'admin',
    [string] $Password = '123456',
    [Parameter(Mandatory = $true)]
    [long] $ProjectId
)

$ErrorActionPreference = 'Stop'
$fail = 0
$script:RpmHttpUserAgent = 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36'

function Get-AccessToken([string]$u, [string]$p) {
    $b = @{ clientId = $ClientId; grantType = 'password'; tenantId = '000000'; username = $u; password = $p } | ConvertTo-Json -Compress
    $r = Invoke-RestMethod -Uri "$BaseUrl/auth/login" -Method Post -Headers @{ 'User-Agent' = $script:RpmHttpUserAgent } -ContentType 'application/json;charset=UTF-8' -Body $b -TimeoutSec 20
    if ($r.code -ne 200) { throw "login failed code=$($r.code) msg=$($r.msg)" }
    return [string]$r.data.access_token
}

function Assert-Ok([string]$label, [object]$resp) {
    if ($null -eq $resp -or $resp.code -ne 200) {
        $code = if ($null -eq $resp) { 'null' } else { $resp.code }
        Write-Host "FAIL $label code=$code" -ForegroundColor Red
        $script:fail++
        return $false
    }
    Write-Host "OK $label" -ForegroundColor Green
    return $true
}

Write-Host "[rpm_lifecycle_readonly_smoke] projectId=$ProjectId" -ForegroundColor Cyan
$tok = Get-AccessToken $Username $Password
$h = @{ Authorization = "Bearer $tok"; clientid = $ClientId; 'User-Agent' = $script:RpmHttpUserAgent }

$detail = Invoke-RestMethod -Uri "$BaseUrl/rpm/project/$ProjectId" -Headers $h -TimeoutSec 30
Assert-Ok "GET /rpm/project/{id}" $detail | Out-Null

$trace = Invoke-RestMethod -Uri "$BaseUrl/rpm/project/$ProjectId/processTrace/list" -Headers $h -TimeoutSec 30
if (Assert-Ok "GET /rpm/project/{id}/processTrace/list" $trace) {
    $cnt = if ($trace.data) { @($trace.data).Count } else { 0 }
    Write-Host "  processTrace rows=$cnt"
    if ($trace.data) {
        $byType = @($trace.data) | Group-Object traceType | ForEach-Object { "$($_.Name)=$($_.Count)" }
        if ($byType) { Write-Host "  processTrace types: $($byType -join ', ')" }
    }
}

$closure = Invoke-RestMethod -Uri "$BaseUrl/rpm/project/closure/$ProjectId" -Headers $h -TimeoutSec 30
Assert-Ok "GET /rpm/project/closure/{id}" $closure | Out-Null

$statusLog = Invoke-RestMethod -Uri "$BaseUrl/rpm/project/$ProjectId/statusLog/list?pageNum=1&pageSize=10" -Headers $h -TimeoutSec 30
Assert-Ok "GET /rpm/project/{id}/statusLog/list" $statusLog | Out-Null

$changeList = Invoke-RestMethod -Uri "$BaseUrl/rpm/project/changeRequest/list?projectId=$ProjectId&pageNum=1&pageSize=5" -Headers $h -TimeoutSec 30
Assert-Ok "GET /rpm/project/changeRequest/list" $changeList | Out-Null

$statusReqList = Invoke-RestMethod -Uri "$BaseUrl/rpm/project/statusRequest/list?projectId=$ProjectId&pageNum=1&pageSize=5" -Headers $h -TimeoutSec 30
Assert-Ok "GET /rpm/project/statusRequest/list" $statusReqList | Out-Null

if ($fail -gt 0) { exit 1 }
Write-Host "`n[rpm_lifecycle_readonly_smoke] all OK" -ForegroundColor Green
exit 0
