<#
.SYNOPSIS
  RPM apply-form parse smoke (DOCX full-field regression + optional PDF M1).

.DESCRIPTION
  HTTP verification for POST /rpm/project/applyForm/parse/{projectId}.
  DOCX: full field assertions (cover+8 body sections+members title/position split)
  PDF: optional -IncludePdfParse (8-member field parity vs DOCX when -Strict)
  Persist: -IncludeMemberPersist / -IncludeBudgetPersist simulate UI save round-trip
  Historical: -IncludeHistoricalArchive exercises projectArchive draft -> parse -> confirm
  UI Regression Guide: use -IncludeUiRegressionGuide for detailed manual steps

.EXAMPLE
  $env:RPM_MYSQL_PWD='123456'
  .\script\shell\rpm_applyform_parse_smoke.ps1 -Strict -IncludeBudgetPersist -SkipMysql

.EXAMPLE
  .\script\shell\rpm_applyform_parse_smoke.ps1 -IncludePdfParse -PdfOssId 1234567890 -Strict

.EXAMPLE
  # Full regression with detailed UI guide output
  .\script\shell\rpm_applyform_parse_smoke.ps1 -IncludeUiRegressionGuide -Strict
#>
param(
    [string] $BaseUrl = 'http://127.0.0.1:8080',
    [string] $Username = 'admin',
    [string] $Password = '123456',
    [string] $TenantId = '000000',
    [string] $ClientId = 'e5cd7e4891bf95d1d19206ce24a7b32e',
    [long]   $ProjectId = 2058808855381372929,
    [long]   $DocxOssId = 2059151171908427777,
    [long]   $PdfOssId = 2058835477618741250,
    [string] $SlaveDb = 'rpm_research_project',
    [string] $Mysql = 'mysql',
    [string] $MysqlHost = '127.0.0.1',
    [int]    $MysqlPort = 3306,
    [string] $MysqlUser = 'root',
    [switch] $SkipMysql,
    [switch] $SkipDocxParse,
    [switch] $IncludePdfParse,
    [switch] $IncludeMemberPersist,
    [switch] $IncludeBudgetPersist,
    [switch] $IncludeHistoricalArchive,
    [switch] $IncludeUiRegressionGuide,
    [switch] $Strict
)

$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

$failed = New-Object System.Collections.Generic.List[string]
$passed = New-Object System.Collections.Generic.List[string]

function Write-Step($m) { Write-Host "[rpm_parse] $m" -ForegroundColor Cyan }
function Pass($n) { $passed.Add($n); Write-Host "  PASS: $n" -ForegroundColor Green }
function Fail($n) { $failed.Add($n); Write-Host "  FAIL: $n" -ForegroundColor Red }

function ConvertTo-JsonUtf8Body($bodyObj) {
    $json = $bodyObj | ConvertTo-Json -Compress -Depth 8
    return [System.Text.Encoding]::UTF8.GetBytes($json)
}

function Get-Token {
    # 登录须用字符串 JSON（与 rpm_api_serial_acceptance 一致）；UTF-8 字节体会触发 api-decrypt 误判
    $loginJson = @{
        clientId   = $ClientId
        grantType  = 'password'
        tenantId   = $TenantId
        username   = $Username
        password   = $Password
    } | ConvertTo-Json -Compress -Depth 8
    $login = Invoke-RestMethod -Uri ($BaseUrl + '/auth/login') -Method Post `
        -Headers @{ 'User-Agent' = 'rpm-parse-smoke' } `
        -ContentType 'application/json;charset=UTF-8' `
        -Body $loginJson `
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

function Invoke-Json($method, $uri, $headers, $bodyObj, [switch]$Utf8Bytes) {
    $p = @{ Uri = $uri; Method = $method; Headers = $headers; TimeoutSec = 120 }
    if ($null -ne $bodyObj) {
        $json = $bodyObj | ConvertTo-Json -Compress -Depth 20
        $p.ContentType = 'application/json;charset=UTF-8'
        # 默认字符串 JSON（避免 byte[] 被误解析为裸数字）；含中文 PUT 可显式 -Utf8Bytes
        if ($Utf8Bytes) {
            $p.Body = [System.Text.Encoding]::UTF8.GetBytes($json)
        } else {
            $p.Body = $json
        }
    }
    return Invoke-RestMethod @p
}

function Test-DocxParseResult($d) {
    if (-not $d) { throw 'parse response data empty' }
    Pass 'parse API 200 + data non-empty'

    $coverFields = @{}
    if ([string]::IsNullOrWhiteSpace($d.reportingUnit)) { throw 'reportingUnit empty' }
    $coverFields['reportingUnit'] = $d.reportingUnit
    Pass ("[cover] reportingUnit=" + $d.reportingUnit)

    if (-not $d.applyFillDate) {
        Write-Host '  WARN: applyFillDate empty' -ForegroundColor Yellow
    } else {
        $coverFields['applyFillDate'] = $d.applyFillDate
        Pass ("[cover] applyFillDate=" + $d.applyFillDate)
    }

    if ([string]::IsNullOrWhiteSpace($d.projectName)) {
        if ($Strict) { throw 'docx projectName empty' }
    } else {
        $coverFields['projectName'] = $d.projectName
        Pass ("[cover] projectName=" + $d.projectName)
    }

    if (-not [string]::IsNullOrWhiteSpace($d.leaderName)) {
        $coverFields['leaderName'] = $d.leaderName
        Pass ("[cover] leaderName=" + $d.leaderName)
    } elseif ($Strict) {
        throw 'docx leaderName empty'
    }

    Pass ("[cover] fields=" + $coverFields.Count + "/4")

    $members = $d.memberList
    if (-not $members -or $members.Count -lt 1) { throw "memberList empty" }
    Pass ("[member] memberList.Count=" + $members.Count + " (target: 8)")

    $memberWithTitle = 0
    $memberWithPosition = 0
    $memberWithBoth = 0
    foreach ($m in $members) {
        if ($m.name -and $m.name.Length -gt 0) {
            $hasTitle = -not [string]::IsNullOrWhiteSpace($m.title)
            $hasPosition = -not [string]::IsNullOrWhiteSpace($m.position)
            if ($hasTitle) { $memberWithTitle++ }
            if ($hasPosition) { $memberWithPosition++ }
            if ($hasTitle -and $hasPosition) { $memberWithBoth++ }
        }
    }
    Pass ("[member] title=$memberWithTitle position=$memberWithPosition both=$memberWithBoth")

    if ($memberWithBoth -lt [math]::Min(4, $members.Count)) {
        Write-Host "  WARN: title/position split may be weak (both=$memberWithBoth)" -ForegroundColor Yellow
    }

    $m1 = $members | Where-Object { $_.name -and $_.name.Length -gt 0 } | Select-Object -First 1
    if ($m1) {
        Pass ("[member sample] name=" + $m1.name + " title=" + $m1.title + " position=" + $m1.position)
    }

    if ($d.budgetLines -and $d.budgetLines.Count -gt 0) {
        $budgetNonZero = @($d.budgetLines | Where-Object { $_.amountWan -and [decimal]$_.amountWan -gt 0 })
        Pass ("[budget] budgetLines.Count=" + $d.budgetLines.Count + " nonZero=" + $budgetNonZero.Count)
        if ($Strict -and $budgetNonZero.Count -lt 1) {
            throw 'docx budgetLines has no non-zero amount rows'
        }
        $d17 = $d.budgetLines | Where-Object { $_.subjectCode -eq 'D17' } | Select-Object -First 1
        if ($Strict -and $d17 -and [decimal]$d17.amountWan -ne 2.8) {
            throw ("docx D17 software expected 2.8 actual=" + $d17.amountWan)
        }
    } elseif ($Strict) {
        throw 'docx budgetLines missing in parse result'
    }

    $sectionNames = @(
        'backgroundNecessity', 'researchFoundation', 'progressPlan', 'expectedTarget',
        'researchSummary', 'innovationPoints', 'technicalRoute', 'expectedBenefits'
    )

    $sections = @(
        $d.backgroundNecessity, $d.researchFoundation, $d.progressPlan, $d.expectedTarget,
        $d.researchSummary, $d.innovationPoints, $d.technicalRoute, $d.expectedBenefits
    )

    $nonEmpty = 0
    $longContent = 0
    for ($i = 0; $i -lt 8; $i++) {
        $val = $sections[$i]
        $name = $sectionNames[$i]
        $len = if ($val) { $val.Trim().Length } else { 0 }
        $ok = $len -gt 10
        if ($ok) { $nonEmpty++ }
        if ($len -gt 50) { $longContent++ }
        $mark = if ($ok) { 'OK' } else { '--' }
        Write-Host "    $mark [$name] len=$len" -ForegroundColor $(if ($ok) { 'DarkGray' } else { 'Yellow' })
    }

    if ($nonEmpty -lt 4) { throw "section non-empty count too low: $nonEmpty/8" }
    Pass ("[body] non-empty=$nonEmpty/8 long(>50)=$longContent/8")

    if ($d.parseNotes) {
        $parseNotesStr = $d.parseNotes -join '; '
        Pass ("[parseNotes] " + $parseNotesStr.Substring(0, [math]::Min(100, $parseNotesStr.Length)))
        if (($d.parseNotes | Where-Object { $_ -match 'PDF|OCR' }).Count -gt 0) {
            Write-Host '  WARN: docx parseNotes mentions PDF/OCR' -ForegroundColor Yellow
        }
    }

    $totalScore = $coverFields.Count * 5 + $memberWithBoth * 10 + $nonEmpty * 5 + $longContent * 2
    Pass ("[score] estimate=$totalScore")
}

function Compare-PdfMembersToDocx($pdfMembers, $docxMembers) {
    if (-not $docxMembers -or $docxMembers.Count -lt 1) {
        throw 'docx baseline memberList empty; run docx parse before pdf strict compare'
    }
    if ($pdfMembers.Count -ne $docxMembers.Count) {
        throw "pdf member count=$($pdfMembers.Count) docx count=$($docxMembers.Count)"
    }
    $fields = @('education', 'major', 'title', 'position')
    foreach ($exp in $docxMembers) {
        if (-not $exp.name) { continue }
        $act = $pdfMembers | Where-Object { $_.name -eq $exp.name } | Select-Object -First 1
        if (-not $act) { throw "pdf member missing name=$($exp.name)" }
        foreach ($field in $fields) {
            $ev = [string]$exp.$field
            $av = [string]$act.$field
            if ($ev.Trim() -ne $av.Trim()) {
                throw "member $($exp.name) $field expected=$ev actual=$av"
            }
        }
        if ([string]::IsNullOrWhiteSpace($act.projectRole)) {
            throw "member $($exp.name) projectRole empty"
        }
    }
    Pass ("pdf memberList $($pdfMembers.Count)/$($docxMembers.Count) fields match docx baseline")
}

function Normalize-ApplyFormText([string]$s) {
    if ([string]::IsNullOrWhiteSpace($s)) { return '' }
    return ($s -replace '\s+', '')
}

function Compare-PdfBodyToDocx($pdf, $docx) {
    if (-not $docx) {
        Write-Host '  WARN: Strict pdf body parity skipped (no docx baseline)' -ForegroundColor Yellow
        return
    }
    $sectionNames = @(
        'backgroundNecessity', 'researchFoundation', 'progressPlan', 'expectedTarget',
        'researchSummary', 'innovationPoints', 'technicalRoute', 'expectedBenefits'
    )
    $weakRatio = @{
        researchFoundation = 0.65
        innovationPoints   = 0.65
        expectedBenefits   = 0.65
    }
    $defaultRatio = 0.75
    $nonEmpty = 0
    foreach ($name in $sectionNames) {
        $dv = [string]$docx.$name
        $pv = [string]$pdf.$name
        $dl = if ($dv) { $dv.Trim().Length } else { 0 }
        $pl = if ($pv) { $pv.Trim().Length } else { 0 }
        if ($pl -lt 10) { throw "pdf body $name too short: $pl" }
        $nonEmpty++
        $minRatio = if ($weakRatio.ContainsKey($name)) { $weakRatio[$name] } else { $defaultRatio }
        if ($dl -gt 0 -and $pl -lt [math]::Floor($dl * $minRatio)) {
            throw "pdf body $name len=$pl docx=$dl below ratio $minRatio"
        }
        $na = Normalize-ApplyFormText $dv
        $nb = Normalize-ApplyFormText $pv
        $prefixLen = [math]::Min(24, [math]::Min($na.Length, $nb.Length))
        if ($prefixLen -gt 0 -and $na.Substring(0, $prefixLen) -ne $nb.Substring(0, $prefixLen)) {
            Write-Host "  WARN: pdf body $name prefix differs from docx" -ForegroundColor Yellow
        }
        Pass ("pdf [body] $name len=$pl docx=$dl")
    }
    Pass ("pdf [body] non-empty=$nonEmpty/8")
}

function Test-PdfParseResult($d, $docxMembers, $docxData) {
    if (-not $d) { throw 'pdf parse response data empty' }
    Pass 'pdf parse API 200 + data non-empty'

    $notesText = ($d.parseNotes -join ' ')
    if ($notesText -notmatch 'PDF|pdf|OCR|manual|member') {
        Write-Host '  WARN: pdf parseNotes may miss M2 hints' -ForegroundColor Yellow
    } else {
        Pass 'pdf parseNotes contains M2 hint'
    }

    $hasCover = -not [string]::IsNullOrWhiteSpace($d.reportingUnit) -and $d.reportingUnit.Length -le 80
    $sections = @($d.backgroundNecessity, $d.researchFoundation, $d.researchSummary)
    $hasBody = ($sections | Where-Object { $_ -and $_.Trim().Length -gt 5 }).Count -ge 1
    if (-not $hasCover -and -not $hasBody) { throw 'pdf parse: no cover or body fields recognized' }
    Pass 'pdf parse recognized cover or body fields'

    $members = $d.memberList
    if (-not $members -or $members.Count -lt 1) {
        throw 'pdf memberList empty'
    }
    Pass ("pdf memberList.Count=" + $members.Count + " (target: 8)")

    if ($Strict) {
        if ($members.Count -ne 8) { throw "pdf memberList expected 8 actual=$($members.Count)" }
        $withEdu = ($members | Where-Object { $_.education -and $_.education.Trim().Length -gt 0 }).Count
        $withMajor = ($members | Where-Object { $_.major -and $_.major.Trim().Length -gt 0 }).Count
        if ($withEdu -lt 8) { throw "pdf members with education=$withEdu/8" }
        if ($withMajor -lt 8) { throw "pdf members with major=$withMajor/8" }
        Pass ("pdf member completeness education=$withEdu/8 major=$withMajor/8")
        if ($docxMembers) {
            Compare-PdfMembersToDocx $members $docxMembers
        } else {
            Write-Host '  WARN: Strict pdf without docx baseline; field parity skipped' -ForegroundColor Yellow
        }
        Compare-PdfBodyToDocx $d $docxData
        if ($docxData.projectName -and "$($docxData.projectName)".Trim().Length -gt 0) {
            if ([string]::IsNullOrWhiteSpace($d.projectName)) { throw 'pdf projectName empty while docx has value' }
            if ("$($d.projectName)".Trim() -ne "$($docxData.projectName)".Trim()) {
                throw ("pdf projectName mismatch expected=$($docxData.projectName) actual=$($d.projectName)")
            }
            Pass ("pdf [cover] projectName=" + $d.projectName)
        }
    } else {
        $m1 = $members | Select-Object -First 1
        Pass ("pdf member sample name=" + $m1.name + " edu=" + $m1.education + " major=" + $m1.major)
    }

    if ($d.budgetLines -and $d.budgetLines.Count -gt 0) {
        $budgetNonZero = @($d.budgetLines | Where-Object { $_.amountWan -and [decimal]$_.amountWan -gt 0 })
        Pass ("pdf [budget] budgetLines.Count=" + $d.budgetLines.Count + " nonZero=" + $budgetNonZero.Count)
        if ($Strict -and $budgetNonZero.Count -gt 6) {
            throw ("pdf budgetLines too many non-zero rows (likely mis-parse): " + $budgetNonZero.Count)
        }
        $d17 = $d.budgetLines | Where-Object { $_.subjectCode -eq 'D17' } | Select-Object -First 1
        if ($Strict -and $d17 -and [decimal]$d17.amountWan -ne 2.8) {
            throw ("pdf D17 software expected 2.8 actual=" + $d17.amountWan)
        }
    } elseif ($Strict) {
        throw 'pdf budgetLines missing in parse result'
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

function Convert-ParseBudgetToSaveItems($budgetLines) {
    $items = @()
    foreach ($line in $budgetLines) {
        $wan = [decimal]0
        if ($null -ne $line.amountWan) { $wan = [decimal]$line.amountWan }
        $items += @{
            subjectCode = $line.subjectCode
            subjectName = $line.subjectName
            amount      = [math]::Round($wan * 10000, 2)
            sortOrder   = $line.sortOrder
            remark      = $line.remark
        }
    }
    return $items
}

function Test-BudgetPersistRoundTrip($auth, $projectId, $ossId) {
    Write-Step "UI substitute: parse docx -> PUT applyBudget -> GET verify (projectId=$projectId)"
    $getProj = Invoke-Json 'GET' ($BaseUrl + "/rpm/project/$projectId") $auth $null
    Assert-Code $getProj 'GET project before budget persist'
    if ("$($getProj.data.applyStatus)" -ne '0') {
        throw "project must be draft applyStatus=0 actual=$($getProj.data.applyStatus)"
    }
    Pass 'GET project draft ok (budget persist)'

    $backupItems = $null
    $getBudget0 = Invoke-Json 'GET' ($BaseUrl + "/rpm/project/applyBudget/$projectId") $auth $null
    Assert-Code $getBudget0 'GET applyBudget before persist'
    if ($getBudget0.data -and $getBudget0.data.items) {
        $backupItems = @($getBudget0.data.items | ForEach-Object {
            @{
                subjectCode = $_.subjectCode
                subjectName = $_.subjectName
                amount      = $_.amount
                sortOrder   = $_.sortOrder
                remark      = $_.remark
            }
        })
    }

    $parseResp = Invoke-Json 'POST' ($BaseUrl + "/rpm/project/applyForm/parse/$projectId") $auth @{ ossId = $ossId }
    Assert-Code $parseResp 'parse docx for budget persist'
    $parsed = $parseResp.data
    if (-not $parsed.budgetLines -or $parsed.budgetLines.Count -lt 1) {
        throw 'parse docx budgetLines empty, cannot test budget persist'
    }
    $d17Parse = $parsed.budgetLines | Where-Object { $_.subjectCode -eq 'D17' } | Select-Object -First 1
    if (-not $d17Parse -or [decimal]$d17Parse.amountWan -ne 2.8) {
        throw ("parse D17 expected 2.8 wan actual=" + $d17Parse.amountWan)
    }
    Pass 'parse docx budgetLines D17=2.8 wan'

    $saveBody = @{
        projectId = [long]$projectId
        items     = (Convert-ParseBudgetToSaveItems $parsed.budgetLines)
    }
    $saveResp = Invoke-Json 'PUT' ($BaseUrl + '/rpm/project/applyBudget/save') $auth $saveBody
    Assert-Code $saveResp 'PUT applyBudget/save with parsed lines'
    Pass 'PUT applyBudget/save ok'

    $getBudget1 = Invoke-Json 'GET' ($BaseUrl + "/rpm/project/applyBudget/$projectId") $auth $null
    Assert-Code $getBudget1 'GET applyBudget after persist'
    $d17Saved = $getBudget1.data.items | Where-Object { $_.subjectCode -eq 'D17' } | Select-Object -First 1
    if (-not $d17Saved) { throw 'saved budget missing D17 row' }
    $expectedYuan = [math]::Round(2.8 * 10000, 2)
    if ([decimal]$d17Saved.amount -ne $expectedYuan) {
        throw ("saved D17 amount expected $expectedYuan yuan actual=$($d17Saved.amount)")
    }
    Pass ("budget round-trip D17=$($d17Saved.amount) yuan (2.8 wan)")

    if ($null -ne $backupItems) {
        try {
            $restoreResp = Invoke-Json 'PUT' ($BaseUrl + '/rpm/project/applyBudget/save') $auth @{
                projectId = [long]$projectId
                items     = $backupItems
            }
            Assert-Code $restoreResp 'restore original applyBudget'
            Pass 'restored original applyBudget after test'
        } catch {
            Write-Host "  WARN: restore original budget failed (persist test still valid): $($_.Exception.Message)" -ForegroundColor Yellow
        }
    } else {
        Write-Host '  INFO: no original budget items to restore' -ForegroundColor DarkGray
    }
}

function Test-HistoricalArchiveRoundTrip($auth, $ossId) {
    Write-Step 'Historical archive: POST draft -> PUT draft -> parse -> confirm -> GET'
    $create = Invoke-Json 'POST' ($BaseUrl + '/rpm/projectArchive/draft') $auth $null
    Assert-Code $create 'POST projectArchive/draft'
    $hid = [long]$create.data
    if ($hid -le 0) { throw 'historical draft id empty' }
    Pass ("historical draft created id=$hid")

    $today = (Get-Date).ToString('yyyy-MM-dd')
    $saveDraft = @{
        projectId          = $hid
        projectName        = '冒烟-历史项目补录'
        projectCategory    = 'A'
        leaderUserId       = 1
        undertakingDeptId  = 103
        planStartDate      = $today
        planEndDate        = $today
        closureSummary     = '结题摘要（冒烟）'
        acceptanceResult   = '验收通过（冒烟）'
        applyAttachmentOssIds = "$ossId"
    }
    $upd = Invoke-Json 'PUT' ($BaseUrl + '/rpm/projectArchive/draft') $auth $saveDraft -Utf8Bytes
    Assert-Code $upd 'PUT projectArchive/draft'
    Pass 'PUT historical draft ok'

    if ($ossId -gt 0) {
        $parse = Invoke-Json 'POST' ($BaseUrl + "/rpm/project/applyForm/parse/$hid") $auth @{ ossId = $ossId }
        Assert-Code $parse 'parse on historical draft'
        Pass 'parse historical draft ok'
    }

    $confirm = Invoke-Json 'PUT' ($BaseUrl + "/rpm/projectArchive/confirm/$hid") $auth $null
    Assert-Code $confirm 'PUT projectArchive/confirm'
    Pass 'confirm historical archive ok'

    $detail = Invoke-Json 'GET' ($BaseUrl + "/rpm/projectArchive/$hid") $auth $null
    Assert-Code $detail 'GET projectArchive detail'
    if ("$($detail.data.projectStatus)" -ne 'ARCHIVED') {
        throw "expected ARCHIVED actual=$($detail.data.projectStatus)"
    }
    Pass 'GET historical detail projectStatus=ARCHIVED'

    try {
        $del = Invoke-RestMethod -Uri ($BaseUrl + "/rpm/projectArchive/draft/$hid") -Method Delete -Headers $auth -TimeoutSec 60
        Write-Host '  INFO: archived project delete skipped (expected guard)' -ForegroundColor DarkGray
    } catch {
        Write-Host '  INFO: delete archived draft rejected as expected' -ForegroundColor DarkGray
    }
}

function Invoke-ParseSmoke($auth, $projectId, $ossId, $label, $testFn) {
    Write-Step ("POST /rpm/project/applyForm/parse/$projectId ossId=$ossId ($label)")
    $parseResp = Invoke-Json 'POST' ($BaseUrl + "/rpm/project/applyForm/parse/$projectId") $auth @{ ossId = $ossId }
    Assert-Code $parseResp ("applyForm/parse/$label")
    & $testFn $parseResp.data
    return $parseResp.data
}

try {
    Write-Step '=== RPM apply-form parse smoke start ==='
    Write-Step "BaseUrl=$BaseUrl ProjectId=$ProjectId DocxOssId=$DocxOssId IncludePdfParse=$IncludePdfParse PdfOssId=$PdfOssId"

    $token = Get-Token
    $auth = Get-Auth $token
    Write-Step ('login ok token prefix=' + $token.Substring(0, 8))

    $docxMembers = $null
    $docxData = $null
    if (-not $SkipDocxParse) {
        $docxData = Invoke-ParseSmoke $auth $ProjectId $DocxOssId 'docx' ${function:Test-DocxParseResult}
        if ($docxData -and $docxData.memberList) { $docxMembers = $docxData.memberList }
    } else {
        Write-Step 'SkipDocxParse set, skipping docx branch'
    }

    if ($IncludePdfParse) {
        if ($PdfOssId -le 0) {
            throw 'IncludePdfParse requires -PdfOssId (no PDF fixture in OSS by default)'
        }
        Invoke-ParseSmoke $auth $ProjectId $PdfOssId 'pdf' { param($d) Test-PdfParseResult $d $docxMembers $docxData } | Out-Null
    }

    if ($IncludeMemberPersist) {
        if ($PdfOssId -le 0) {
            throw 'IncludeMemberPersist requires -PdfOssId'
        }
        Test-MemberPersistRoundTrip $auth $ProjectId $PdfOssId
    }

    if ($IncludeBudgetPersist) {
        if ($DocxOssId -le 0) {
            throw 'IncludeBudgetPersist requires -DocxOssId'
        }
        Test-BudgetPersistRoundTrip $auth $ProjectId $DocxOssId
    }

    if ($IncludeHistoricalArchive) {
        if ($DocxOssId -le 0) {
            throw 'IncludeHistoricalArchive requires -DocxOssId'
        }
        Test-HistoricalArchiveRoundTrip $auth $DocxOssId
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

$uiGuide = @"

Browser UI regression (manual): login admin, open draft project $ProjectId,
upload attachment, parse-from-attachment, verify cover/members/8 sections, save and reopen.
See docs/rpm_applyform_parse_guide.md for full checklist.
"@

if ($IncludeUiRegressionGuide) {
    Write-Host $uiGuide -ForegroundColor Cyan
} else {
    Write-Host $uiGuide -ForegroundColor Magenta
}

Write-Step "Summary pass=$($passed.Count) fail=$($failed.Count)"
foreach ($p in $passed) { Write-Host "  + $p" -ForegroundColor Green }
foreach ($f in $failed) { Write-Host "  - $f" -ForegroundColor Red }

if ($failed.Count -gt 0) {
    if ($Strict) { exit 1 }
    exit 2
}
Write-Host 'HTTP parse smoke passed.' -ForegroundColor Green
exit 0
