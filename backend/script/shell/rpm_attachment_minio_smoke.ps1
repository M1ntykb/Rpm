<#
.SYNOPSIS
  RPM 各模块附件上传/下载 MinIO 联调冒烟（HTTP + 可选 MySQL 交叉验证）。

.DESCRIPTION
  覆盖与前端 FileUpload 相同的后端链路：
  - POST /resource/oss/upload
  - GET  /resource/oss/listByIds/{ids}
  - GET  /resource/oss/download/{ossId}
  - PUT  /rpm/project（申报附件 applyAttachmentOssIds）
  - GET/PUT /rpm/apply/plan（申报计划 attachmentOssIds）
  - POST /rpm/project/file（项目材料）
  - POST /rpm/project/milestone（里程碑附件）
  - POST /rpm/project/export（列表 Excel 导出，非附件本体）

.EXAMPLE
  .\script\shell\rpm_attachment_minio_smoke.ps1

.EXAMPLE
  $env:RPM_MYSQL_PWD='123456'; .\script\shell\rpm_attachment_minio_smoke.ps1 -Strict
#>
param(
    [string] $BaseUrl = 'http://127.0.0.1:8080',
    [string] $Username = 'admin',
    [string] $Password = '123456',
    [string] $TenantId = '000000',
    [string] $ClientId = 'e5cd7e4891bf95d1d19206ce24a7b32e',
    [long] $ApplyProjectId = 400001,
    [long] $ApplyPlanId = 300001,
    [long] $InProgressProjectId = 490003,
    [long] $DocTypeId = 9100100000000000002,
    [string] $SlaveDb = 'rpm_research_project',
    [string] $Mysql = 'mysql',
    [string] $MysqlHost = '127.0.0.1',
    [int] $MysqlPort = 3306,
    [string] $MysqlUser = 'root',
    [switch] $SkipMysql,
    [switch] $SkipExport,
    [switch] $Strict
)

$ErrorActionPreference = 'Stop'
$failed = New-Object System.Collections.Generic.List[string]
$passed = New-Object System.Collections.Generic.List[string]

function Write-Step($m) { Write-Host "[rpm_attach] $m" -ForegroundColor Cyan }
function Pass($n) { $passed.Add($n); Write-Host "  PASS: $n" -ForegroundColor Green }
function Fail($n) { $failed.Add($n); Write-Host "  FAIL: $n" -ForegroundColor Red }

function Get-Token {
    $login = Invoke-RestMethod -Uri ($BaseUrl + '/auth/login') -Method Post `
        -Headers @{ 'User-Agent' = 'rpm-attach-smoke' } `
        -ContentType 'application/json;charset=UTF-8' `
        -Body (@{ clientId = $ClientId; grantType = 'password'; tenantId = $TenantId; username = $Username; password = $Password } | ConvertTo-Json -Compress) `
        -TimeoutSec 60
    if ([int]$login.code -ne 200) { throw "login code=$($login.code) msg=$($login.msg)" }
    $t = $login.data.access_token; if (-not $t) { $t = $login.data.accessToken }
    if (-not $t) { throw 'empty token' }
    return $t
}

function Get-Auth($token) {
    return @{ Authorization = "Bearer $token"; clientid = $ClientId; 'User-Agent' = 'rpm-attach-smoke' }
}

function Assert-Code($resp, $step) {
    if ($null -eq $resp -or [int]$resp.code -ne 200) {
        throw "$step code=$($resp.code) msg=$($resp.msg)"
    }
}

function Upload-OssFile($token, [string] $marker) {
    $tmp = Join-Path $env:TEMP ("rpm_attach_" + [Guid]::NewGuid().ToString('N') + '.txt')
    Set-Content -Path $tmp -Value $marker -Encoding UTF8
    $raw = curl.exe -s -X POST ($BaseUrl + '/resource/oss/upload') `
        -H ("Authorization: Bearer " + $token) -H ("clientid: " + $ClientId) `
        -F ("file=@" + $tmp + ';type=text/plain')
    Remove-Item $tmp -Force -ErrorAction SilentlyContinue
    $resp = $raw | ConvertFrom-Json
    Assert-Code $resp 'oss upload'
    if ($resp.data.url -notmatch '/rpm/') { throw "oss url missing /rpm/: $($resp.data.url)" }
    return @{ ossId = [string]$resp.data.ossId; url = [string]$resp.data.url; marker = $marker }
}

function Download-Oss($token, [string] $ossId, [string] $expectMarker) {
    $out = Join-Path $env:TEMP ("rpm_dl_" + [Guid]::NewGuid().ToString('N') + '.bin')
    $code = curl.exe -s -o $out -w '%{http_code}' `
        -H ("Authorization: Bearer " + $token) -H ("clientid: " + $ClientId) `
        ($BaseUrl + '/resource/oss/download/' + $ossId)
    if ("$code" -ne '200') { throw "download http=$code ossId=$ossId" }
    $body = [Text.Encoding]::UTF8.GetString([IO.File]::ReadAllBytes($out))
    Remove-Item $out -Force -ErrorAction SilentlyContinue
    if ($body -notlike "*$expectMarker*") { throw 'download content mismatch' }
}

function Invoke-Json($method, $uri, $headers, $bodyObj) {
    $p = @{ Uri = $uri; Method = $method; Headers = $headers; TimeoutSec = 120 }
    if ($null -ne $bodyObj) {
        $p.ContentType = 'application/json;charset=UTF-8'
        $p.Body = ($bodyObj | ConvertTo-Json -Compress -Depth 12)
    }
    return Invoke-RestMethod @p
}

try {
    Write-Step 'login'
    $token = Get-Token
    $auth = Get-Auth $token
    Pass 'login'

    Write-Step 'oss upload + listByIds + download (FileUpload core)'
    $f1 = Upload-OssFile $token 'apply attachment smoke'
    Pass ("oss upload ossId=$($f1.ossId)")
    $byIds = Invoke-Json Get ($BaseUrl + '/resource/oss/listByIds/' + $f1.ossId) $auth $null
    Assert-Code $byIds 'listByIds'
    if ($byIds.data.Count -lt 1) { throw 'listByIds empty' }
    Pass 'oss listByIds'
    Download-Oss $token $f1.ossId $f1.marker
    Pass 'oss download'

    Write-Step "project apply attachment PUT /rpm/project projectId=$ApplyProjectId"
    $proj = Invoke-Json Get ($BaseUrl + '/rpm/project/' + $ApplyProjectId) $auth $null
    Assert-Code $proj 'get project'
    $bo = $proj.data
    if ($null -eq $bo) { throw 'project data null' }
    $bo | Add-Member -NotePropertyName applyAttachmentOssIds -NotePropertyValue $f1.ossId -Force
    $edit = Invoke-Json Put ($BaseUrl + '/rpm/project') $auth $bo
    Assert-Code $edit 'edit project applyAttachment'
    Pass 'project applyAttachment save'

    $proj2 = Invoke-Json Get ($BaseUrl + '/rpm/project/' + $ApplyProjectId) $auth $null
    Assert-Code $proj2 'get project after edit'
    if ("$($proj2.data.applyAttachmentOssIds)" -ne $f1.ossId) {
        throw "applyAttachmentOssIds mismatch: $($proj2.data.applyAttachmentOssIds)"
    }
    Pass 'project applyAttachment readback'

    Write-Step "apply plan attachment GET/PUT /rpm/apply/plan planId=$ApplyPlanId"
    $f4 = Upload-OssFile $token 'apply plan attachment smoke'
    $plan = Invoke-Json Get ($BaseUrl + '/rpm/apply/plan/' + $ApplyPlanId) $auth $null
    Assert-Code $plan 'get apply plan'
    $planBo = $plan.data
    if ($null -eq $planBo) { throw 'apply plan data null' }
    $planBo | Add-Member -NotePropertyName attachmentOssIds -NotePropertyValue $f4.ossId -Force
    $editPlan = Invoke-Json Put ($BaseUrl + '/rpm/apply/plan') $auth $planBo
    Assert-Code $editPlan 'edit apply plan attachment'
    Pass 'apply plan attachment save'
    $plan2 = Invoke-Json Get ($BaseUrl + '/rpm/apply/plan/' + $ApplyPlanId) $auth $null
    Assert-Code $plan2 'get apply plan after edit'
    if ("$($plan2.data.attachmentOssIds)" -ne $f4.ossId) {
        throw "apply plan attachmentOssIds mismatch: $($plan2.data.attachmentOssIds)"
    }
    Pass 'apply plan attachment readback'
    $byIdsPlan = Invoke-Json Get ($BaseUrl + '/resource/oss/listByIds/' + $f4.ossId) $auth $null
    Assert-Code $byIdsPlan 'apply plan listByIds'
    $planUrl = [string]$byIdsPlan.data[0].url
    if ($planUrl -notmatch 'X-Amz-Signature|Signature=') {
        throw "apply plan listByIds url not presigned: $planUrl"
    }
    Pass 'apply plan listByIds presigned url'
    Download-Oss $token $f4.ossId $f4.marker
    Pass 'apply plan attachment download'

    Write-Step 'project file material POST /rpm/project/file'
    $f2 = Upload-OssFile $token 'project file material smoke'
    $fileBo = @{
        projectId  = $InProgressProjectId
        docTypeId  = $DocTypeId
        ossId      = [long]$f2.ossId
        fileName   = 'minio-smoke-material.txt'
        remark     = 'attachment smoke'
    }
    $addFile = Invoke-Json Post ($BaseUrl + '/rpm/project/file') $auth $fileBo
    Assert-Code $addFile 'add project file'
    Pass 'project file add'

    $fileList = Invoke-Json Get ($BaseUrl + "/rpm/project/file/list?pageNum=1&pageSize=20&projectId=$InProgressProjectId") $auth $null
    Assert-Code $fileList 'list project file'
    $hit = $fileList.rows | Where-Object { "$($_.ossId)" -eq $f2.ossId }
    if (-not $hit) { throw 'project file not found in list' }
    Pass 'project file list contains new row'
    Download-Oss $token $f2.ossId $f2.marker
    Pass 'project file oss download'

    Write-Step 'milestone attachment POST /rpm/project/milestone'
    $f3 = Upload-OssFile $token 'milestone attachment smoke'
    $msBo = @{
        projectId         = $InProgressProjectId
        milestoneName     = ('MinIO附件冒烟-' + (Get-Date -Format 'HHmmss'))
        milestoneType     = 'PHASE'
        milestoneStatus   = '1'
        attachmentOssIds  = $f3.ossId
        remark            = 'attachment smoke'
    }
    $addMs = Invoke-Json Post ($BaseUrl + '/rpm/project/milestone') $auth $msBo
    Assert-Code $addMs 'add milestone'
    Pass 'milestone attachment save'
    Download-Oss $token $f3.ossId $f3.marker
    Pass 'milestone attachment download'

    if (-not $SkipExport) {
        Write-Step 'project list export POST /rpm/project/export'
        $exportPath = Join-Path $env:TEMP ('rpm_project_export_' + [Guid]::NewGuid().ToString('N') + '.xlsx')
        $code = curl.exe -s -o $exportPath -w '%{http_code}' -X POST ($BaseUrl + '/rpm/project/export') `
            -H ("Authorization: Bearer " + $token) -H ("clientid: " + $ClientId) `
            -H 'Content-Type: application/json;charset=UTF-8' -d '{}'
        if ("$code" -ne '200') { throw "export http=$code" }
        $len = (Get-Item $exportPath).Length
        if ($len -lt 100) { throw "export file too small: $len bytes" }
        Remove-Item $exportPath -Force -ErrorAction SilentlyContinue
        Pass "project export excel bytes>=100"
    }

    if (-not $SkipMysql -and -not [string]::IsNullOrEmpty($env:RPM_MYSQL_PWD)) {
        Write-Step 'mysql cross-check'
        $env:MYSQL_PWD = $env:RPM_MYSQL_PWD
        $row1 = & $Mysql -h $MysqlHost -P $MysqlPort -u $MysqlUser --default-character-set=utf8mb4 `
            ("--database=$SlaveDb") --batch --skip-column-names -e `
            "SELECT apply_attachment_oss_ids FROM rpm_project WHERE project_id=$ApplyProjectId;"
        if ("$row1".Trim() -ne $f1.ossId) { throw "db apply_attachment_oss_ids=$row1" }
        Pass 'mysql apply_attachment_oss_ids'
        $rowPlan = & $Mysql -h $MysqlHost -P $MysqlPort -u $MysqlUser --default-character-set=utf8mb4 `
            ("--database=$SlaveDb") --batch --skip-column-names -e `
            "SELECT attachment_oss_ids FROM rpm_apply_plan WHERE plan_id=$ApplyPlanId;"
        if ("$rowPlan".Trim() -ne $f4.ossId) { throw "db attachment_oss_ids=$rowPlan" }
        Pass 'mysql rpm_apply_plan attachment_oss_ids'
        $row2 = & $Mysql -h $MysqlHost -P $MysqlPort -u $MysqlUser --default-character-set=utf8mb4 `
            ("--database=$SlaveDb") --batch --skip-column-names -e `
            "SELECT COUNT(*) FROM rpm_project_file WHERE project_id=$InProgressProjectId AND oss_id=$($f2.ossId) AND del_flag='0';"
        if ([int]"$row2".Trim() -lt 1) { throw 'db rpm_project_file row missing' }
        Pass 'mysql rpm_project_file row'
        Remove-Item Env:\MYSQL_PWD -ErrorAction SilentlyContinue
    }
} catch {
    Fail $_.Exception.Message
}

Write-Step "Summary pass=$($passed.Count) fail=$($failed.Count)"
foreach ($p in $passed) { Write-Host "  + $p" -ForegroundColor Green }
foreach ($f in $failed) { Write-Host "  - $f" -ForegroundColor Red }

if ($failed.Count -gt 0) {
    if ($Strict) { exit 1 }
    exit 2
}
exit 0
