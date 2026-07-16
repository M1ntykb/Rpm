<#
.SYNOPSIS
  P0：OCR 解析结果与前端 UI 契约校验（API 层，替代部分 UI 手测）。

.EXAMPLE
  .\script\shell\rpm_applyform_ocr_p0_verify.ps1
  .\script\shell\rpm_applyform_ocr_p0_verify.ps1 -ScanOssId 2069667404466495489
#>
param(
    [string] $BaseUrl = 'http://127.0.0.1:8080',
    [string] $Username = 'admin',
    [string] $Password = '123456',
    [string] $TenantId = '000000',
    [string] $ClientId = 'e5cd7e4891bf95d1d19206ce24a7b32e',
    [long]   $ProjectId = 2058808855381372929,
    [long]   $DocxOssId = 2059151171908427777,
    [long]   $ScanOssId = 0,
    [int]    $OcrMemberTrustCount = 7,
    [int]    $ParseTimeoutSec = 600
)

$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

$failed = New-Object System.Collections.Generic.List[string]
$passed = New-Object System.Collections.Generic.List[string]

function Pass($n) { $passed.Add($n); Write-Host "  PASS: $n" -ForegroundColor Green }
function Fail($n) { $failed.Add($n); Write-Host "  FAIL: $n" -ForegroundColor Red }

function Get-Token {
    $login = Invoke-RestMethod -Uri ($BaseUrl + '/auth/login') -Method Post `
        -ContentType 'application/json;charset=UTF-8' `
        -Body (@{ clientId = $ClientId; grantType = 'password'; tenantId = $TenantId; username = $Username; password = $Password } | ConvertTo-Json -Compress) `
        -TimeoutSec 60
    if ([int]$login.code -ne 200) { throw "login code=$($login.code)" }
    $t = $login.data.access_token; if (-not $t) { $t = $login.data.accessToken }
    if (-not $t) { throw 'empty token' }
    return $t
}

function Test-IsOcrParseResult($d) {
    $name = [string]$d.templateName + ' ' + [string]$d.originalFileName
    $notes = ($d.parseNotes -join ' ')
    return ($name + ' ' + $notes) -match 'OCR|ocr|扫描|Tesseract|人工核对'
}

function Test-ShouldAutoApply($d) { return -not (Test-IsOcrParseResult $d) }

function Test-ShouldIncludeMemberDefault($d) {
    if (Test-IsOcrParseResult $d) { return $false }
    return $true
}

function Test-NeedsOcrMemberHint($d) {
    return (Test-IsOcrParseResult $d)
}

function Invoke-Parse($token, $ossId) {
    $auth = @{ Authorization = "Bearer $token"; clientid = $ClientId }
    return Invoke-RestMethod -Uri ($BaseUrl + "/rpm/project/applyForm/parse/$ProjectId") -Method Post `
        -Headers $auth -ContentType 'application/json;charset=UTF-8' `
        -Body (@{ ossId = [string]$ossId } | ConvertTo-Json -Compress) -TimeoutSec $ParseTimeoutSec
}

try {
    Write-Host '[p0_verify] === OCR UI contract verify ===' -ForegroundColor Cyan
    $token = Get-Token
    Pass 'login ok'

    Write-Host '[p0_verify] docx parse (non-OCR auto-apply path)' -ForegroundColor Cyan
    $docx = Invoke-Parse $token $DocxOssId
    if ([int]$docx.code -ne 200) { throw "docx parse code=$($docx.code)" }
    if (Test-ShouldAutoApply $docx.data) { Pass 'docx shouldAutoApply=true (historicalArchive one-click OK)' }
    else { Fail 'docx shouldAutoApply expected true' }
    if (Test-ShouldIncludeMemberDefault $docx.data) { Pass 'docx memberList default include=true' }
    else { Fail 'docx member default include expected true' }

    if ($ScanOssId -le 0) {
        Write-Host '[p0_verify] no ScanOssId; upload scan PDF via scan_ocr_smoke first or pass -ScanOssId' -ForegroundColor Yellow
        Write-Host '[p0_verify] skip OCR branch checks' -ForegroundColor Yellow
    } else {
        Write-Host "[p0_verify] scan OCR parse ossId=$ScanOssId (timeout ${ParseTimeoutSec}s)" -ForegroundColor Cyan
        $scan = Invoke-Parse $token $ScanOssId
        if ([int]$scan.code -ne 200) { throw "scan parse code=$($scan.code) msg=$($scan.msg)" }
        $d = $scan.data
        Pass 'scan OCR parse API 200'

        if (Test-IsOcrParseResult $d) { Pass 'isOcrParseResult=true' } else { Fail 'isOcrParseResult expected true' }
        if (-not (Test-ShouldAutoApply $d)) { Pass 'shouldAutoApply=false (preview dialog path)' } else { Fail 'OCR shouldAutoApply expected false' }

        if (-not (Test-ShouldIncludeMemberDefault $d)) { Pass 'OCR memberList default NOT included (manual opt-in)' }
        else { Fail 'OCR memberList should not default include' }

        if (Test-NeedsOcrMemberHint $d) { Pass 'needsOcrMemberHint=true (warning alert in dialog)' }
        else { Fail 'OCR needsOcrMemberHint expected true' }

        $mc = 0; if ($d.memberList) { $mc = $d.memberList.Count }
        $rc = @($d.recognizedFields.PSObject.Properties | Where-Object { $_.Value -eq $true }).Count
        Pass "recognizedFields=$rc members=$mc template=$($d.templateName)"
    }

    Write-Host "[p0_verify] Summary pass=$($passed.Count) fail=$($failed.Count)" -ForegroundColor Cyan
    if ($failed.Count -gt 0) { exit 1 }
    Write-Host 'P0 UI contract verify passed.' -ForegroundColor Green
    exit 0
} catch {
    Fail $_.Exception.Message
    exit 1
}
