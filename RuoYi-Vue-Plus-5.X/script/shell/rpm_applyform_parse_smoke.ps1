<#
.SYNOPSIS
  RPM apply-form parse smoke (DOCX + optional PDF M1).

.DESCRIPTION
  HTTP verification for POST /rpm/project/applyForm/parse/{projectId}.
  Supports docx (full assertions) and optional -IncludePdfParse (relaxed M1 checks).

.EXAMPLE
  $env:RPM_MYSQL_PWD='123456'
  .\script\shell\rpm_applyform_parse_smoke.ps1 -Strict

.EXAMPLE
  .\script\shell\rpm_applyform_parse_smoke.ps1 -IncludePdfParse -PdfOssId 1234567890 -Strict
#>
param(
    [string] $BaseUrl = 'http://127.0.0.1:8080',
    [string] $Username = 'admin',
    [string] $Password = '123456',
    [string] $TenantId = '000000',
    [string] $ClientId = 'e5cd7e4891bf95d1d19206ce24a7b32e',
    [long]   $ProjectId = 2058808855381372929,
    [long]   $DocxOssId = 2058814057509457921,
    [long]   $PdfOssId = 0,
    [string] $SlaveDb = 'rpm_research_project',
    [string] $Mysql = 'mysql',
    [string] $MysqlHost = '127.0.0.1',
    [int]    $MysqlPort = 3306,
    [string] $MysqlUser = 'root',
    [switch] $SkipMysql,
    [switch] $SkipDocxParse,
    [switch] $IncludePdfParse,
    [switch] $IncludeMemberPersist,
    [switch] $Strict
)

$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

$failed = New-Object System.Collections.Generic.List[string]
$passed = New-Object System.Collections.Generic.List[string]

function Write-Step($m) { Write-Host "[rpm_parse] $m" -ForegroundColor Cyan }
function Pass($n) { $passed.Add($n); Write-Host "  PASS: $n" -ForegroundColor Green }
function Fail($n) { $failed.Add($n); Write-Host "  FAIL: $n" -ForegroundColor Red }

function Get-Token {
    $login = Invoke-RestMethod -Uri ($BaseUrl + '/auth/login') -Method Post `
        -Headers @{ 'User-Agent' = 'rpm-parse-smoke' } `
        -ContentType 'application/json;charset=UTF-8' `
        -Body (@{ clientId = $ClientId; grantType = 'password'; tenantId = $TenantId; username = $Username; password = $Password } | ConvertTo-Json -Compress) `
        -TimeoutSec 60
    if ([int]$login.code -ne 200) { throw "login code=$($login.code) msg=$($login.msg)" }
    $t = $login.data.access_token; if (-not $t) { $t = $login.data.accessToken }
    if (-not $t) { throw 'empty token' }
    return $t
}

function Get-Auth($token) {
    return @{ Authorization = "Bearer $token"; clientid = $ClientId; 'User-Agent' = 'rpm-parse-smoke' }
}

function Assert-Code($resp, $step) {
    if ($null -eq $resp -or [int]$resp.code -ne 200) {
        throw "$step code=$($resp.code) msg=$($resp.msg)"
    }
}

function Invoke-Json($method, $uri, $headers, $bodyObj) {
    $p = @{ Uri = $uri; Method = $method; Headers = $headers; TimeoutSec = 120 }
    if ($null -ne $bodyObj) {
        $p.ContentType = 'application/json;charset=UTF-8'
        $p.Body = ($bodyObj | ConvertTo-Json -Compress -Depth 8)
    }
    return Invoke-RestMethod @p
}

function Test-DocxParseResult($d) {
    if (-not $d) { throw 'parse response data empty' }
    Pass 'parse API 200 + data non-empty'

    if ([string]::IsNullOrWhiteSpace($d.reportingUnit)) { throw 'reportingUnit empty' }
    Pass ("reportingUnit=" + $d.reportingUnit)

    if (-not $d.applyFillDate) {
        Write-Host '  WARN: applyFillDate empty' -ForegroundColor Yellow
    } else {
        Pass ("applyFillDate=" + $d.applyFillDate)
    }

    $members = $d.memberList
    if (-not $members -or $members.Count -lt 1) { throw "memberList empty" }
    Pass ("memberList.Count=" + $members.Count)

    $m1 = $members | Where-Object { $_.name -and $_.name.Length -gt 0 } | Select-Object -First 1
    if ($m1) {
        Pass ("member sample name=" + $m1.name + " title=" + $m1.title + " position=" + $m1.position)
    }

    $sections = @(
        $d.backgroundNecessity, $d.researchFoundation, $d.progressPlan, $d.expectedTarget,
        $d.researchSummary, $d.innovationPoints, $d.technicalRoute, $d.expectedBenefits
    )
    $nonEmpty = ($sections | Where-Object { $_ -and $_.Trim().Length -gt 10 }).Count
    if ($nonEmpty -lt 4) { throw "section non-empty count too low: $nonEmpty/8" }
    Pass ("body sections non-empty=$nonEmpty/8 (>=4)")

    if ($d.parseNotes -and ($d.parseNotes | Where-Object { $_ -match 'PDF|OCR' }).Count -gt 0) {
        Write-Host '  WARN: docx parseNotes mentions PDF/OCR' -ForegroundColor Yellow
    }
}

function Test-PdfParseResult($d) {
    if (-not $d) { throw 'pdf parse response data empty' }
    Pass 'pdf parse API 200 + data non-empty'

    $notesText = ($d.parseNotes -join ' ')
    if ($notesText -notmatch 'PDF|pdf|成员|人工') {
        Write-Host '  WARN: pdf parseNotes may miss M2 hints' -ForegroundColor Yellow
    } else {
        Pass 'pdf parseNotes contains M2 hint'
    }

    $hasCover = -not [string]::IsNullOrWhiteSpace($d.reportingUnit) -and $d.reportingUnit.Length -le 80
    $sections = @($d.backgroundNecessity, $d.researchFoundation, $d.researchSummary)
    $hasBody = ($sections | Where-Object { $_ -and $_.Trim().Length -gt 5 }).Count -ge 1
    if (-not $hasCover -and -not $hasBody) { throw 'pdf parse: no cover or body fields recognized' }
    Pass 'pdf parse recognized cover or body fields'

    if ($d.memberList -and $d.memberList.Count -ge 1) {
        Pass ("pdf memberList.Count=" + $d.memberList.Count + " (M2 row parse)")
    } else {
        Write-Host '  WARN: pdf memberList empty (scan PDF or layout may need OCR M2)' -ForegroundColor Yellow
    }
}

function Test-MemberPersistRoundTrip($auth, $projectId, $ossId) {
    Write-Step "UI regression substitute: GET -> parse pdf -> PUT members -> GET verify (projectId=$projectId)"
    $get1 = Invoke-Json 'GET' ($BaseUrl + "/rpm/project/$projectId") $auth $null
    Assert-Code $get1 'GET project before persist'
    $project = $get1.data
    if (-not $project) { throw 'project data empty' }
    if ("$($project.applyStatus)" -ne '0') { throw "project must be draft applyStatus=0 actual=$($project.applyStatus)" }
    Pass 'GET project draft ok'

    $backupMembers = @()
    if ($project.memberList) {
        $backupMembers = @($project.memberList | ForEach-Object {
            @{
                name        = $_.name
                gender      = $_.gender
                age         = $_.age
                education   = $_.education
                major       = $_.major
                title       = $_.title
                position    = $_.position
                projectRole = $_.projectRole
            }
        })
    }

    $parseResp = Invoke-Json 'POST' ($BaseUrl + "/rpm/project/applyForm/parse/$projectId") $auth @{ ossId = $ossId }
    Assert-Code $parseResp 'parse pdf for persist'
    $parsed = $parseResp.data
    if (-not $parsed.memberList -or $parsed.memberList.Count -lt 1) {
        throw 'parse pdf memberList empty, cannot test persist'
    }
    Pass ("parse pdf members for persist count=" + $parsed.memberList.Count)

    $expectedFirstName = $parsed.memberList[0].name
    if ([string]::IsNullOrWhiteSpace($expectedFirstName)) { throw 'first parsed member name empty' }

    $project.memberList = @($parsed.memberList | ForEach-Object {
        @{
            name        = $_.name
            gender      = $_.gender
            age         = $_.age
            education   = $_.education
            major       = $_.major
            title       = $_.title
            position    = $_.position
            projectRole = $_.projectRole
        }
    })

    $putResp = Invoke-Json 'PUT' ($BaseUrl + '/rpm/project') $auth $project
    Assert-Code $putResp 'PUT project with parsed members'
    Pass 'PUT project with parsed memberList'

    $get2 = Invoke-Json 'GET' ($BaseUrl + "/rpm/project/$projectId") $auth $null
    Assert-Code $get2 'GET project after persist'
    $saved = $get2.data
    if (-not $saved.memberList -or $saved.memberList.Count -lt $parsed.memberList.Count) {
        throw "member persist failed saved=$($saved.memberList.Count) expected>=$($parsed.memberList.Count)"
    }
    Pass ("GET after persist memberList.Count=" + $saved.memberList.Count)

    $savedFirst = ($saved.memberList | Where-Object { $_.name -eq $expectedFirstName } | Select-Object -First 1)
    if (-not $savedFirst) { throw "saved members missing first parsed name=$expectedFirstName" }
    Pass ("member name round-trip ok name=$expectedFirstName")

    if ($backupMembers.Count -gt 0) {
        $get3 = Invoke-Json 'GET' ($BaseUrl + "/rpm/project/$projectId") $auth $null
        Assert-Code $get3 'GET project before restore'
        $restoreBo = $get3.data
        $restoreBo.memberList = $backupMembers
        try {
            $restoreResp = Invoke-Json 'PUT' ($BaseUrl + '/rpm/project') $auth $restoreBo
            Assert-Code $restoreResp 'restore original members'
            Pass 'restored original memberList after test'
        } catch {
            Write-Host "  WARN: restore original members failed (persist test still valid): $($_.Exception.Message)" -ForegroundColor Yellow
        }
    } else {
        Write-Host '  INFO: no original members to restore' -ForegroundColor DarkGray
    }
}

function Invoke-ParseSmoke($auth, $projectId, $ossId, $label, $testFn) {
    Write-Step ("POST /rpm/project/applyForm/parse/$projectId ossId=$ossId ($label)")
    $parseResp = Invoke-Json 'POST' ($BaseUrl + "/rpm/project/applyForm/parse/$projectId") $auth @{ ossId = $ossId }
    Assert-Code $parseResp ("applyForm/parse/$label")
    & $testFn $parseResp.data
}

try {
    Write-Step '=== RPM apply-form parse smoke start ==='
    Write-Step "BaseUrl=$BaseUrl ProjectId=$ProjectId DocxOssId=$DocxOssId IncludePdfParse=$IncludePdfParse PdfOssId=$PdfOssId"

    $token = Get-Token
    $auth = Get-Auth $token
    Write-Step ('login ok token prefix=' + $token.Substring(0, 8))

    if (-not $SkipDocxParse) {
        Invoke-ParseSmoke $auth $ProjectId $DocxOssId 'docx' ${function:Test-DocxParseResult}
    } else {
        Write-Step 'SkipDocxParse set, skipping docx branch'
    }

    if ($IncludePdfParse) {
        if ($PdfOssId -le 0) {
            throw 'IncludePdfParse requires -PdfOssId (no PDF fixture in OSS by default)'
        }
        Invoke-ParseSmoke $auth $ProjectId $PdfOssId 'pdf' ${function:Test-PdfParseResult}
    }

    if ($IncludeMemberPersist) {
        if ($PdfOssId -le 0) {
            throw 'IncludeMemberPersist requires -PdfOssId'
        }
        Test-MemberPersistRoundTrip $auth $ProjectId $PdfOssId
    }

    if (-not $SkipMysql -and -not [string]::IsNullOrEmpty($env:RPM_MYSQL_PWD)) {
        Write-Step 'MySQL cross-check apply_status'
        $env:MYSQL_PWD = $env:RPM_MYSQL_PWD
        $rowStatus = & $Mysql -h $MysqlHost -P $MysqlPort -u $MysqlUser --default-character-set=utf8mb4 `
            ("--database=$SlaveDb") --batch --skip-column-names -e `
            "SELECT apply_status FROM rpm_project WHERE project_id=$ProjectId;"
        if ("$rowStatus".Trim() -ne '0') { throw "project apply_status expected draft(0) actual=$rowStatus" }
        Pass 'mysql rpm_project.apply_status=0'

        if (-not $SkipDocxParse) {
            $rowOss = & $Mysql -h $MysqlHost -P $MysqlPort -u $MysqlUser --default-character-set=utf8mb4 `
                ("--database=$SlaveDb") --batch --skip-column-names -e `
                "SELECT apply_attachment_oss_ids FROM rpm_project WHERE project_id=$ProjectId;"
            if ("$rowOss".Trim() -notlike "*$DocxOssId*") {
                Write-Host "  WARN: project attachment oss list may not include DocxOssId=$DocxOssId (actual=$rowOss)" -ForegroundColor Yellow
            } else {
                Pass 'mysql apply_attachment_oss_ids contains DocxOssId'
            }
        }
        Remove-Item Env:\MYSQL_PWD -ErrorAction SilentlyContinue
    }

    Write-Step '=== HTTP parse verification done ==='
} catch {
    Fail $_.Exception.Message
}

Write-Host @"

==================== Browser UI manual regression (optional) ====================
1. Login with rpm:project:edit, open draft project $ProjectId
2. Upload docx/pdf attachment, click parse-from-attachment
3. Preview fields, apply to form, save draft, reopen to verify persistence
4. Archive screenshots for release evidence
================================================================================
"@ -ForegroundColor Magenta

Write-Step "Summary pass=$($passed.Count) fail=$($failed.Count)"
foreach ($p in $passed) { Write-Host "  + $p" -ForegroundColor Green }
foreach ($f in $failed) { Write-Host "  - $f" -ForegroundColor Red }

if ($failed.Count -gt 0) {
    if ($Strict) { exit 1 }
    exit 2
}
Write-Host 'HTTP parse smoke passed.' -ForegroundColor Green
exit 0
