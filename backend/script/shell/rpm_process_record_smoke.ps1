# 过程记录 API 冒烟：list + export 权限探测（需 admin 登录）
param(
    [string]$BaseUrl = 'http://127.0.0.1:8080',
    [string]$ClientId = 'e5cd7e4891bf95d1d19206ce24a7b32e',
    [string]$TenantId = '000000',
    [string]$Username = 'admin',
    [string]$Password = '123456',
    [long]$ProjectId = 0
)

$ErrorActionPreference = 'Stop'

function Get-RpmToken {
    $loginBody = @{
        clientId  = $ClientId
        grantType = 'password'
        tenantId  = $TenantId
        username  = $Username
        password  = $Password
    } | ConvertTo-Json
    $login = Invoke-RestMethod -Method Post -Uri "$BaseUrl/auth/login" -ContentType 'application/json' -Body $loginBody
    if ($login.code -ne 200) { throw "login failed: $($login.msg)" }
    $token = $login.data.accessToken
    if (-not $token) { $token = $login.data.access_token }
    if (-not $token) { throw 'login failed: empty token' }
    return $token
}

$token = Get-RpmToken
$headers = @{ Authorization = "Bearer $token"; clientid = $ClientId }

Write-Host '== processTrace/list (portfolio) =='
$list = Invoke-RestMethod -Method Get -Uri "$BaseUrl/rpm/project/processTrace/list?maxRows=5" -Headers $headers
Write-Host ("rows: {0}" -f @($list.data).Count)

if ($ProjectId -gt 0) {
    Write-Host "== processTrace/list (project $ProjectId) =="
    $proj = Invoke-RestMethod -Method Get -Uri "$BaseUrl/rpm/project/$ProjectId/processTrace/list" -Headers $headers
    Write-Host ("rows: {0}" -f @($proj.data).Count)

    $types = @($proj.data | Group-Object traceType | ForEach-Object { "{0}:{1}" -f $_.Name, $_.Count })
    if ($types.Count -gt 0) { Write-Host ("traceType dist: {0}" -f ($types -join ', ')) }

    foreach ($tt in @('CLOSURE_APPLY', 'TERMINATE_EFFECT', 'TERMINATE_RESTORE', 'BUDGET_REVISION')) {
        $filtered = Invoke-RestMethod -Method Get -Uri "$BaseUrl/rpm/project/$ProjectId/processTrace/list?traceType=$tt" -Headers $headers
        Write-Host ("  filter {0}: {1} row(s)" -f $tt, @($filtered.data).Count)
    }

    Write-Host '== processTrace/export (admin edit) =='
    try {
        Invoke-WebRequest -Method Post -Uri "$BaseUrl/rpm/project/$ProjectId/processTrace/export" -Headers $headers -OutFile "$env:TEMP\rpm_process_record_smoke.xlsx"
        Write-Host 'export OK'
    } catch {
        Write-Warning ("export failed: {0}" -f $_.Exception.Message)
    }
}

Write-Host 'DONE'
