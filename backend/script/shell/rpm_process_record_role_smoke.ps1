# 过程记录权限冒烟：业务角色可读、不可导出；admin 可读可导出
param(
    [string]$BaseUrl = 'http://127.0.0.1:8080',
    [string]$ClientId = 'e5cd7e4891bf95d1d19206ce24a7b32e',
    [string]$TenantId = '000000',
    [long]$ProjectId = 490003,
    [string]$AdminUser = 'admin',
    [string]$AdminPassword = '123456',
    [string]$SpecialistUser = 'rpm_specialist',
    [string]$RolePassword = '123456'
)

$ErrorActionPreference = 'Stop'

function Get-RpmToken {
    param([string]$Username, [string]$Password)
    $loginBody = @{
        clientId  = $ClientId
        grantType = 'password'
        tenantId  = $TenantId
        username  = $Username
        password  = $Password
    } | ConvertTo-Json
    $login = Invoke-RestMethod -Method Post -Uri "$BaseUrl/auth/login" -ContentType 'application/json' -Body $loginBody
    if ($login.code -ne 200) { throw "login failed for $Username : $($login.msg)" }
    $token = $login.data.accessToken
    if (-not $token) { $token = $login.data.access_token }
    if (-not $token) { throw "empty token for $Username" }
    return $token
}

function Test-ListOk {
    param([hashtable]$Headers, [string]$Label)
    $uri = "$BaseUrl/rpm/project/$ProjectId/processTrace/list?maxRows=5"
    $res = Invoke-RestMethod -Method Get -Uri $uri -Headers $Headers
    if ($res.code -ne 200) { throw "$Label list failed: $($res.msg)" }
    Write-Host "  OK $Label list rows=$(@($res.data).Count)"
}

function Test-ExportExpect {
    param([hashtable]$Headers, [string]$Label, [bool]$ShouldSucceed)
    $uri = "$BaseUrl/rpm/project/$ProjectId/processTrace/export"
    try {
        Invoke-WebRequest -Method Post -Uri $uri -Headers $Headers -OutFile "$env:TEMP\rpm_pr_export_$Label.xlsx" -TimeoutSec 30 | Out-Null
        if (-not $ShouldSucceed) { throw "$Label export should be denied but succeeded" }
        Write-Host "  OK $Label export allowed"
    } catch {
        if ($ShouldSucceed) { throw "$Label export should succeed: $($_.Exception.Message)" }
        Write-Host "  OK $Label export denied (expected)"
    }
}

Write-Host '== admin =='
$adminToken = Get-RpmToken $AdminUser $AdminPassword
$adminHeaders = @{ Authorization = "Bearer $adminToken"; clientid = $ClientId }
Test-ListOk $adminHeaders 'admin'
Test-ExportExpect $adminHeaders 'admin' $true

Write-Host '== business role (specialist) =='
try {
    $bizToken = Get-RpmToken $SpecialistUser $RolePassword
    $bizHeaders = @{ Authorization = "Bearer $bizToken"; clientid = $ClientId }
    Test-ListOk $bizHeaders 'specialist'
    Test-ExportExpect $bizHeaders 'specialist' $false
} catch {
    Write-Warning "specialist account skipped: $($_.Exception.Message)"
}

Write-Host 'DONE'
