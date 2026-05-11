# 子任务 B：在研模块（里程碑 / 预算执行 / 成果登记）列表接口冒烟
# 依赖：后端已启、GET /auth/code 200、验证码关闭；登录返回 data.access_token（下划线）
param(
    [string] $BaseUrl = 'http://127.0.0.1:8080',
    [string] $ClientId = 'e5cd7e4891bf95d1d19206ce24a7b32e',
    [long] $ProjectId = 400003,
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

if ($fail -gt 0) { exit 1 }
Write-Host "`n[rpm_inprogress_module_smoke] all OK" -ForegroundColor Green
exit 0
