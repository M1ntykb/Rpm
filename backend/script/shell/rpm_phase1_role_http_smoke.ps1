# Phase-1 role HTTP smoke: three RPM test accounts vs workflow list + all-task monitor.
# Requires application-dev.yml: api-decrypt.enabled=false, captcha.enable=false (restart admin).
# Default users (after rpm_phase1_smoke_test_users_seed.sql): rpm_specialist_t / rpm_manager_t / rpm_admin_t, password admin123.
param(
    [string] $BaseUrl = "http://127.0.0.1:8080",
    [string] $TenantId = "000000",
    [string] $ClientId = "e5cd7e4891bf95d1d19206ce24a7b32e",
    [string] $Password = "",
    [string] $SpecialistUser = "",
    [string] $ManagerUser = "",
    [string] $AdminUser = ""
)

$ErrorActionPreference = "Stop"

function Resolve-Default([string] $v, [string] $envName, [string] $fallback) {
    if (-not [string]::IsNullOrWhiteSpace($v)) { return $v }
    $e = [Environment]::GetEnvironmentVariable($envName, "Process")
    if (-not [string]::IsNullOrWhiteSpace($e)) { return $e }
    return $fallback
}

$Password = Resolve-Default $Password "RPM_SMOKE_PWD" "admin123"
$SpecialistUser = Resolve-Default $SpecialistUser "RPM_SMOKE_USER_SPECIALIST" "rpm_specialist_t"
$ManagerUser = Resolve-Default $ManagerUser "RPM_SMOKE_USER_MANAGER" "rpm_manager_t"
$AdminUser = Resolve-Default $AdminUser "RPM_SMOKE_USER_ADMIN" "rpm_admin_t"

$failures = New-Object System.Collections.Generic.List[string]

function Add-Fail([string] $m) {
    $failures.Add($m)
    Write-Host "  FAIL: $m" -ForegroundColor Red
}

function Write-Step([string] $m) {
    Write-Host "[rpm_role_http] $m" -ForegroundColor Cyan
}

function Invoke-JsonPost([string] $uri, [hashtable] $obj) {
    $json = $obj | ConvertTo-Json -Compress -Depth 8
    return Invoke-RestMethod -Uri $uri -Method Post -ContentType "application/json;charset=UTF-8" -Body $json -TimeoutSec 30
}

function Invoke-JsonGet([string] $uri, [hashtable] $headers) {
    return Invoke-RestMethod -Uri $uri -Method Get -Headers $headers -TimeoutSec 30
}

function Get-LoginToken([string] $user) {
    $loginBody = @{
        clientId  = $ClientId
        grantType = "password"
        tenantId  = $TenantId
        username  = $user
        password  = $Password
    }
    $loginResp = Invoke-JsonPost ($BaseUrl + "/auth/login") $loginBody
    if ($null -eq $loginResp -or [int]$loginResp.code -ne 200) {
        throw "login failed for $user code=$($loginResp.code) msg=$($loginResp.msg)"
    }
    $token = $null
    if ($null -ne $loginResp.data) {
        if (-not [string]::IsNullOrWhiteSpace([string]$loginResp.data.accessToken)) {
            $token = $loginResp.data.accessToken
        } elseif (-not [string]::IsNullOrWhiteSpace([string]$loginResp.data.access_token)) {
            $token = $loginResp.data.access_token
        }
    }
    if ([string]::IsNullOrWhiteSpace($token)) {
        throw "login empty token for $user"
    }
    return $token
}

function Try-LoginTokenWithFallback([string] $user, [string] $fallbackUser) {
    try {
        return Get-LoginToken $user
    }
    catch {
        $msg = $_.Exception.Message
        # 历史环境常见：同名测试账号重复导致后端 selectOne 抛错
        $duplicatedUserSignal = ($msg -like '*Expected one result*') -or ($msg -like '*预期一条*')
        if ($duplicatedUserSignal -and -not [string]::IsNullOrWhiteSpace($fallbackUser) -and $fallbackUser -ne $user) {
            Write-Host "  WARN: login user=$user hit duplicate-user error, fallback to $fallbackUser" -ForegroundColor Yellow
            return Get-LoginToken $fallbackUser
        }
        throw
    }
}

function Test-GetBiz([string] $label, [string] $uri, [hashtable] $headers, [int] $expectBizCode) {
    $r = Invoke-JsonGet $uri $headers
    $c = 200
    if ($null -ne $r.code) { $c = [int]$r.code }
    if ($c -ne $expectBizCode) {
        Add-Fail("$label expected biz code $expectBizCode got $c msg=$($r.msg)")
        return $false
    }
    Write-Host "  OK $label (code=$c)" -ForegroundColor Green
    return $true
}

try {
    Write-Step ("GET " + $BaseUrl + "/auth/code")
    $codeInfo = Invoke-RestMethod -Uri ($BaseUrl + "/auth/code") -Method Get -TimeoutSec 10
    $cap = $codeInfo.captchaEnabled
    if ($null -eq $cap -and $null -ne $codeInfo.data) { $cap = $codeInfo.data.captchaEnabled }
    Write-Host ("  captchaEnabled=" + $cap) -ForegroundColor $(if ($cap) { "Yellow" } else { "Green" })

    $cases = @(
        @{ tag = "specialist"; user = $SpecialistUser; fallback = "rpm_specialist_u1"; allWaitExpect = 403 },
        @{ tag = "manager"; user = $ManagerUser; fallback = "rpm_manager_u1"; allWaitExpect = 403 },
        @{ tag = "admin"; user = $AdminUser; fallback = "rpm_admin_u1"; allWaitExpect = 200 }
    )

    foreach ($case in $cases) {
        $u = $case.user
        Write-Step ("login user=" + $u + " (" + $case.tag + ")")
        $tok = Try-LoginTokenWithFallback $u ([string]$case.fallback)
        $h = @{ Authorization = "Bearer " + $tok; clientid = $ClientId }

        $mine = $BaseUrl + "/workflow/task/pageByTaskWait?pageNum=1&pageSize=1"
        [void](Test-GetBiz ("$($case.tag) pageByTaskWait") $mine $h 200)

        $allw = $BaseUrl + "/workflow/task/pageByAllTaskWait?pageNum=1&pageSize=1"
        [void](Test-GetBiz ("$($case.tag) pageByAllTaskWait") $allw $h ([int]$case.allWaitExpect))

        $plist = $BaseUrl + "/rpm/project/list?pageNum=1&pageSize=1"
        [void](Test-GetBiz ("$($case.tag) rpm/project/list") $plist $h 200)
    }
}
catch {
    Add-Fail($_.Exception.Message)
}

Write-Step ("Summary: failed=" + $failures.Count)
if ($failures.Count -gt 0) {
    foreach ($f in $failures) { Write-Host ("  - " + $f) -ForegroundColor Red }
    exit 1
}
exit 0
