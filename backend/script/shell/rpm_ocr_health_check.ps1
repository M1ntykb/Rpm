# RPM OCR health check and diagnostics
# Validates Tesseract install, tessdata, and optional backend OCR endpoints

param(
    [string] $BaseUrl = 'http://127.0.0.1:8080',
    [string] $Username = 'admin',
    [string] $Password = '123456',
    [string] $TenantId = '000000',
    [string] $ClientId = 'e5cd7e4891bf95d1d19206ce24a7b32e',
    [string] $DataDir = '',
    [switch] $CheckTesseractInstall,
    [switch] $CheckBackendOcr,
    [switch] $CheckOcrWithSample,
    [switch] $All
)

$ErrorActionPreference = 'Continue'

if (-not $DataDir) {
    $DataDir = Join-Path $PSScriptRoot '..\..\script\tessdata' | Resolve-Path -ErrorAction SilentlyContinue
    if (-not $DataDir) {
        $DataDir = (Join-Path $PSScriptRoot '..\..\script\tessdata')
    }
}

$checks = @{ passed = 0; failed = 0; warnings = 0 }

function Write-Step($msg) { Write-Host "[OCR-Health] $msg" -ForegroundColor Cyan }
function Write-Pass($msg) { Write-Host "  PASS: $msg" -ForegroundColor Green; $script:checks.passed++ }
function Write-Fail($msg) { Write-Host "  FAIL: $msg" -ForegroundColor Red; $script:checks.failed++ }
function Write-Warn($msg) { Write-Host "  WARN: $msg" -ForegroundColor Yellow; $script:checks.warnings++ }
function Write-Info($msg) { Write-Host "  INFO: $msg" -ForegroundColor DarkGray }

function Get-TesseractExe {
    $cmd = Get-Command tesseract -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }

    $candidates = @(
        'C:\Program Files\Tesseract-OCR\tesseract.exe',
        'C:\Program Files (x86)\Tesseract-OCR\tesseract.exe',
        (Join-Path $PSScriptRoot '..\..\tesseract-ocr\tesseract.exe'),
        (Join-Path $PSScriptRoot '..\..\tesseract-ocr\bin\tesseract.exe')
    )
    foreach ($p in $candidates) {
        $resolved = $p
        try { $resolved = (Resolve-Path $p -ErrorAction Stop).Path } catch {}
        if (Test-Path $resolved) { return $resolved }
    }
    return $null
}

function Test-TesseractInstallation {
    Write-Step 'Checking Tesseract installation'

    $exe = Get-TesseractExe
    if ($exe) {
        try {
            $version = & $exe --version 2>&1 | Select-Object -First 1
            Write-Pass "Tesseract executable: $exe"
            Write-Info "Version: $version"
        } catch {
            Write-Fail "Tesseract found but failed to run: $_"
        }
    } else {
        Write-Fail 'Tesseract not found in PATH or common install locations'
    }

    $userPrefix = [Environment]::GetEnvironmentVariable('TESSDATA_PREFIX', 'User')
    $machinePrefix = [Environment]::GetEnvironmentVariable('TESSDATA_PREFIX', 'Machine')
    $sessionPrefix = $env:TESSDATA_PREFIX

    if ($machinePrefix) {
        Write-Pass "TESSDATA_PREFIX (Machine): $machinePrefix"
    } elseif ($userPrefix) {
        Write-Pass "TESSDATA_PREFIX (User): $userPrefix"
    } elseif ($sessionPrefix) {
        Write-Warn "TESSDATA_PREFIX only in current session: $sessionPrefix"
    } else {
        Write-Warn 'TESSDATA_PREFIX not set (backend may use application-dev.yml datapath or auto-detect)'
    }

    if ($userPrefix -and -not $machinePrefix) { Write-Info "TESSDATA_PREFIX (User): $userPrefix" }

    $searchDirs = @()
    foreach ($d in @($sessionPrefix, $machinePrefix, $userPrefix, $DataDir)) {
        if ($d -and ($searchDirs -notcontains $d) -and (Test-Path $d)) {
            $searchDirs += $d
        }
    }

    if ($searchDirs.Count -eq 0 -and (Test-Path $DataDir)) {
        $searchDirs += $DataDir
    }

    Write-Step "Checking language packs in $($searchDirs.Count) directory(ies)"
    foreach ($dir in $searchDirs) {
        Write-Info "Scanning: $dir"
        foreach ($lang in @('chi_sim', 'eng', 'osd')) {
            $file = Join-Path $dir "$lang.traineddata"
            if (Test-Path $file) {
                $mb = [math]::Round((Get-Item $file).Length / 1MB, 2)
                Write-Pass "$lang.traineddata exists ($mb MB) in $dir"
            } else {
                if ($lang -eq 'osd') {
                    Write-Warn "$lang.traineddata missing in $dir (optional)"
                } else {
                    Write-Fail "$lang.traineddata missing in $dir"
                }
            }
        }
    }

    if ($exe) {
        try {
            $env:TESSDATA_PREFIX = if ($machinePrefix) { $machinePrefix } elseif (Test-Path $DataDir) { $DataDir } else { $sessionPrefix }
            $langs = & $exe --list-langs 2>&1 | Where-Object { $_ -and $_ -notmatch 'List of available' }
            if ($langs -contains 'chi_sim') {
                Write-Pass 'Language list includes chi_sim'
            } else {
                Write-Fail 'Language list missing chi_sim'
            }
            if ($langs -contains 'eng') {
                Write-Pass 'Language list includes eng'
            } else {
                Write-Warn 'Language list missing eng'
            }
            Write-Info ("Languages: " + ($langs -join ', '))
        } catch {
            Write-Warn "Could not list languages: $_"
        }
    }
}

function Get-AuthHeaders {
    $login = Invoke-RestMethod -Uri ($BaseUrl + '/auth/login') -Method Post `
        -ContentType 'application/json;charset=UTF-8' `
        -Body (@{
            clientId = $ClientId
            grantType = 'password'
            tenantId = $TenantId
            username = $Username
            password = $Password
        } | ConvertTo-Json -Compress) `
        -TimeoutSec 30

    if ([int]$login.code -ne 200) {
        throw "login failed code=$($login.code) msg=$($login.msg)"
    }

    $token = $login.data.access_token
    if (-not $token) { $token = $login.data.accessToken }
    if (-not $token) { throw 'empty token' }

    return @{ Authorization = "Bearer $token"; clientid = $ClientId; 'User-Agent' = 'rpm-ocr-health' }
}

function Test-BackendOcrConfig {
    param($authHeaders)

    Write-Step 'Checking backend API reachability'

    try {
        $listResp = Invoke-RestMethod -Uri ($BaseUrl + '/rpm/project/list') `
            -Headers $authHeaders -TimeoutSec 15
        if ([int]$listResp.code -eq 200) {
            Write-Pass 'Backend API reachable (GET /rpm/project/list)'
        } else {
            Write-Fail "Backend list failed code=$($listResp.code) msg=$($listResp.msg)"
        }
    } catch {
        Write-Fail "Backend connection failed: $_"
    }

    try {
        $resp = Invoke-RestMethod -Uri ($BaseUrl + '/rpm/config/apply-form-ocr') `
            -Headers $authHeaders -TimeoutSec 10 -ErrorAction Stop
        if ($resp.data) {
            Write-Pass 'OCR config endpoint available'
            Write-Info "ocr-enabled: $($resp.data.ocrEnabled)"
            Write-Info "tesseract-enabled: $($resp.data.tesseractEnabled)"
        }
    } catch {
        Write-Warn 'OCR config endpoint not available (optional)'
    }
}

function Test-WithSampleParse {
    param($authHeaders, [long] $projectId, [long] $ossId)

    Write-Step "Sample parse test projectId=$projectId ossId=$ossId"

    if ($ossId -le 0) {
        Write-Warn 'No ossId provided, skipping parse test (use -CheckOcrWithSample with backend running and valid ossId)'
        return
    }

    try {
        $parseResp = Invoke-RestMethod -Uri ($BaseUrl + "/rpm/project/applyForm/parse/$projectId") `
            -Method Post -Headers $authHeaders `
            -ContentType 'application/json;charset=UTF-8' `
            -Body (@{ ossId = $ossId } | ConvertTo-Json -Compress) `
            -TimeoutSec 120

        if ([int]$parseResp.code -ne 200) {
            Write-Fail "Parse failed code=$($parseResp.code) msg=$($parseResp.msg)"
            return
        }

        $data = $parseResp.data
        Write-Pass 'Parse API returned 200'

        if ($data.parseNotes) {
            $notes = ($data.parseNotes -join '; ')
            Write-Info "parseNotes: $notes"
            if ($notes -match 'OCR|ocr') {
                Write-Pass 'Parse notes mention OCR path'
            }
        }

        $fieldCount = 0
        if ($data.reportingUnit) { $fieldCount++ }
        if ($data.projectName) { $fieldCount++ }
        if ($data.applyFillDate) { $fieldCount++ }
        Write-Info "Cover fields recognized: $fieldCount/4"

        $memberCount = if ($data.memberList) { $data.memberList.Count } else { 0 }
        Write-Info "Members recognized: $memberCount"
        if ($memberCount -ge 4) {
            Write-Pass "Member count OK ($memberCount >= 4)"
        } elseif ($memberCount -gt 0) {
            Write-Warn "Member count low ($memberCount), may need OCR tuning"
        } else {
            Write-Warn 'No members recognized'
        }
    } catch {
        Write-Fail "Parse request failed: $_"
    }
}

# Default: install check only when no switch specified
if (-not ($CheckTesseractInstall -or $CheckBackendOcr -or $CheckOcrWithSample -or $All)) {
    $CheckTesseractInstall = $true
}

Write-Step '=== RPM OCR Health Check ==='
Write-Info "Project tessdata: $DataDir"

if ($CheckTesseractInstall -or $All) {
    Test-TesseractInstallation
}

if ($CheckBackendOcr -or $All) {
    try {
        $auth = Get-AuthHeaders
        Test-BackendOcrConfig -authHeaders $auth
    } catch {
        Write-Fail "Backend login skipped: $_"
    }
}

if ($CheckOcrWithSample -or $All) {
    try {
        $auth = Get-AuthHeaders
        Test-WithSampleParse -authHeaders $auth -projectId 2058808855381372929 -ossId 0
    } catch {
        Write-Warn "Sample parse skipped: $_"
    }
}

Write-Step '=== Summary ==='
Write-Host "  Passed:   $($checks.passed)" -ForegroundColor Green
Write-Host "  Failed:   $($checks.failed)" -ForegroundColor Red
Write-Host "  Warnings: $($checks.warnings)" -ForegroundColor Yellow

Write-Step '=== Next Steps ==='
if ($checks.failed -gt 0) {
    Write-Host @"
  1. Install Tesseract:
     .\script\shell\rpm_install_tesseract.ps1
  2. Restart IDE and backend (load PATH / TESSDATA_PREFIX)
  3. Re-run:
     .\script\shell\rpm_ocr_health_check.ps1 -CheckTesseractInstall
"@ -ForegroundColor Yellow
} elseif ($checks.warnings -gt 0) {
    Write-Host '  OCR mostly ready; review warnings above (osd optional, member tuning may be needed).' -ForegroundColor DarkGray
} else {
    Write-Host '  OCR environment ready. Run smoke test with PDF ossId when backend is up.' -ForegroundColor Green
}

exit $checks.failed
