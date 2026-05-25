<#
.SYNOPSIS
  MinIO / OSS 联调验收（本机）：健康检查、默认配置、上传、下载、落库交叉验证。

.DESCRIPTION
  走 RuoYi 真实链路：登录 -> POST /resource/oss/upload -> GET /resource/oss/download/{ossId}。
  配置来源为 sys_oss_config + Redis（非 application.yml）。
  需 dev 环境关闭 api 加解密与验证码（application-dev.yml 已默认关闭，修改后需重启 ruoyi-admin）。

  登录 token 字段兼容 access_token / accessToken。
  上传使用 curl.exe 发送 multipart（与现有 RPM 脚本一致，避免 PowerShell 5 无 -Form 问题）。

.EXAMPLE
  .\script\shell\rpm_minio_oss_acceptance.ps1

.EXAMPLE
  $env:RPM_MYSQL_PWD = '123456'
  .\script\shell\rpm_minio_oss_acceptance.ps1 -Strict

.EXAMPLE
  .\script\shell\rpm_minio_oss_acceptance.ps1 -SkipMysql -MinioBrowserUrl 'http://127.0.0.1:9000/minio/rpm/'
#>
param(
    [string] $BaseUrl = 'http://127.0.0.1:8080',
    [ValidateSet('dev','prod')]
    [string] $Env = 'dev',  # prod 时读取 application-prod.yml 逻辑（当前为占位，实际可扩展读 yml 或传 presign 时长）
    [string] $MinioUrl = 'http://127.0.0.1:9000',
    [string] $MinioBrowserUrl = 'http://127.0.0.1:9000/minio/rpm/',
    [string] $Username = 'admin',
    [string] $Password = '123456',
    [string] $TenantId = '000000',
    [string] $ClientId = 'e5cd7e4891bf95d1d19206ce24a7b32e',
    [string] $ExpectedBucket = 'rpm',
    [string] $ExpectedDefaultConfigKey = 'minio',
    [string] $Mysql = 'mysql',
    [string] $MysqlHost = '127.0.0.1',
    [int] $MysqlPort = 3306,
    [string] $MysqlUser = 'root',
    [string] $MysqlDb = 'ry_vue_5.x',
    [switch] $SkipMysql,
    [switch] $SkipMinioHealth,
    [switch] $SkipMinioBrowser,
    [switch] $Strict
)

$ErrorActionPreference = 'Stop'
$script:UserAgent = 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) RuoYi-RPM-MinIO-Acceptance'
$failedChecks = New-Object System.Collections.Generic.List[string]
$warnChecks = New-Object System.Collections.Generic.List[string]
$passCount = 0

function Write-Step([string] $msg) {
    Write-Host "[minio_accept] $msg" -ForegroundColor Cyan
}

function Add-Warn([string] $msg) {
    $warnChecks.Add($msg)
    Write-Host "  WARN: $msg" -ForegroundColor Yellow
}

function Add-Fail([string] $msg) {
    $failedChecks.Add($msg)
    Write-Host "  FAIL: $msg" -ForegroundColor Red
}

function Mark-Pass([string] $name) {
    $script:passCount++
    Write-Host "  PASS[$passCount]: $name" -ForegroundColor Green
}

function Assert-BizSuccess($resp, [string] $stepName) {
    if ($null -eq $resp) {
        throw "$stepName empty response"
    }
    if ($null -ne $resp.code -and [int]$resp.code -ne 200) {
        throw "$stepName business code=$($resp.code), msg=$($resp.msg)"
    }
}

function Get-AuthHeaders([string] $token) {
    return @{
        Authorization = "Bearer $token"
        clientid      = $ClientId
        'User-Agent'  = $script:UserAgent
    }
}

function Invoke-JsonPost([string] $uri, [hashtable] $obj) {
    $json = $obj | ConvertTo-Json -Compress -Depth 8
    return Invoke-RestMethod -Uri $uri -Method Post -Headers @{ 'User-Agent' = $script:UserAgent } `
        -ContentType 'application/json;charset=UTF-8' -Body $json -TimeoutSec 60
}

function Get-LoginToken {
    $loginBody = @{
        clientId  = $ClientId
        grantType = 'password'
        tenantId  = $TenantId
        username  = $Username
        password  = $Password
    }
    $loginResp = Invoke-JsonPost ($BaseUrl + '/auth/login') $loginBody
    Assert-BizSuccess $loginResp 'login'
    $token = $null
    if ($null -ne $loginResp.data) {
        if (-not [string]::IsNullOrWhiteSpace([string]$loginResp.data.access_token)) {
            $token = [string]$loginResp.data.access_token
        } elseif (-not [string]::IsNullOrWhiteSpace([string]$loginResp.data.accessToken)) {
            $token = [string]$loginResp.data.accessToken
        }
    }
    if ([string]::IsNullOrWhiteSpace($token)) {
        throw 'login succeeded but access token is empty'
    }
    return $token
}

function Test-MinioHealth {
    Write-Step "MinIO health: $MinioUrl/minio/health/live"
    try {
        $resp = Invoke-WebRequest -Uri ($MinioUrl.TrimEnd('/') + '/minio/health/live') `
            -UseBasicParsing -TimeoutSec 8 -Headers @{ 'User-Agent' = $script:UserAgent }
        if ([int]$resp.StatusCode -eq 200) {
            Mark-Pass 'minio health live'
        } else {
            Add-Fail("minio health returned status=$($resp.StatusCode)")
        }
    } catch {
        Add-Fail("minio health check failed: $($_.Exception.Message)")
    }
}

function Test-MinioBrowserPath {
    Write-Step "MinIO browser path: $MinioBrowserUrl"
    try {
        $resp = Invoke-WebRequest -Uri $MinioBrowserUrl -UseBasicParsing -TimeoutSec 10 `
            -Headers @{ 'User-Agent' = $script:UserAgent }
        $status = [int]$resp.StatusCode
        if ($status -ge 200 -and $status -lt 400) {
            Mark-Pass "minio browser path status=$status"
        } else {
            Add-Fail("minio browser path status=$status")
        }
    } catch {
        Add-Fail("minio browser path failed: $($_.Exception.Message)")
    }
}

function Test-BackendReachable {
    Write-Step "Backend probe: $BaseUrl/auth/code"
    try {
        $resp = Invoke-WebRequest -Uri ($BaseUrl + '/auth/code') -UseBasicParsing -TimeoutSec 8 `
            -Headers @{ 'User-Agent' = $script:UserAgent }
        if ([int]$resp.StatusCode -eq 200) {
            Mark-Pass 'backend auth/code'
        } else {
            Add-Fail("backend /auth/code status=$($resp.StatusCode)")
        }
    } catch {
        Add-Fail("backend unreachable: $($_.Exception.Message)")
        Write-Host '  hint: start ruoyi-admin (see script/shell/rpm_start_admin_local.ps1)' -ForegroundColor DarkGray
    }
}

function Test-OssConfigInMysql {
    $pwd = $env:RPM_MYSQL_PWD
    if ([string]::IsNullOrEmpty($pwd)) {
        Add-Warn('Skip MySQL oss config check: set env RPM_MYSQL_PWD')
        return
    }

    Write-Step "MySQL sys_oss_config: $MysqlHost`:$MysqlPort / $MysqlDb"
    $sql = @"
SELECT config_key, bucket_name, prefix, status
FROM sys_oss_config
WHERE config_key IN ('minio', 'image')
ORDER BY oss_config_id;
"@
    $env:MYSQL_PWD = $pwd
    try {
        $rows = & $Mysql -h $MysqlHost -P $MysqlPort -u $MysqlUser --default-character-set=utf8mb4 `
            ("--database=$MysqlDb") --batch --skip-column-names -e $sql 2>&1
        if ($LASTEXITCODE -ne 0) {
            Add-Fail("mysql sys_oss_config query exit=$LASTEXITCODE")
            if ($rows) { Write-Host $rows }
            return
        }

        $defaultKey = $null
        foreach ($line in $rows) {
            if ([string]::IsNullOrWhiteSpace("$line")) { continue }
            $parts = "$line".Split("`t")
            if ($parts.Count -lt 4) { continue }
            $cfgKey = $parts[0]
            $bucket = $parts[1]
            $prefix = $parts[2]
            $status = $parts[3]
            Write-Host "    $cfgKey bucket=$bucket prefix=$prefix status=$status" -ForegroundColor Gray
            if ("$status" -eq '0') {
                $defaultKey = $cfgKey
            }
            if ($cfgKey -eq $ExpectedDefaultConfigKey) {
                if ("$bucket" -ne $ExpectedBucket) {
                    Add-Fail("$ExpectedDefaultConfigKey bucket expected '$ExpectedBucket' but got '$bucket'")
                }
            }
        }

        if ([string]::IsNullOrWhiteSpace($defaultKey)) {
            Add-Fail('no default oss config found (status=0)')
        } elseif ("$defaultKey" -ne $ExpectedDefaultConfigKey) {
            Add-Fail("default oss config is '$defaultKey', expected '$ExpectedDefaultConfigKey'")
        } else {
            Mark-Pass "mysql default oss config=$defaultKey bucket=$ExpectedBucket"
        }
    } catch {
        Add-Fail("mysql oss config check failed: $($_.Exception.Message)")
    } finally {
        Remove-Item Env:\MYSQL_PWD -ErrorAction SilentlyContinue
    }
}

function Test-OssUploadDownload {
    Write-Step 'OSS upload/download via RuoYi API'
    try {
        $token = Get-LoginToken
        Mark-Pass 'login'

        $marker = "minio acceptance $(Get-Date -Format o)"
        $tmpUpload = Join-Path $env:TEMP ("minio_accept_" + [Guid]::NewGuid().ToString('N') + '.txt')
        Set-Content -Path $tmpUpload -Value $marker -Encoding UTF8

        $uploadRaw = curl.exe -s -X POST ($BaseUrl + '/resource/oss/upload') `
            -H ("Authorization: Bearer " + $token) `
            -H ("clientid: " + $ClientId) `
            -F ("file=@" + $tmpUpload + ";type=text/plain")
        if ([string]::IsNullOrWhiteSpace($uploadRaw)) {
            throw 'upload empty response'
        }
        $upload = $uploadRaw | ConvertFrom-Json
        Assert-BizSuccess $upload 'upload'

        $url = [string]$upload.data.url
        $ossId = [string]$upload.data.ossId
        $fileName = [string]$upload.data.fileName
        if ([string]::IsNullOrWhiteSpace($url) -or [string]::IsNullOrWhiteSpace($ossId)) {
            throw 'upload response missing url or ossId'
        }

        $bucketPath = "$ExpectedBucket/"
        if ($url -notmatch [regex]::Escape($bucketPath)) {
            Add-Fail("upload url missing bucket path '$bucketPath': $url")
        } elseif ($ExpectedDefaultConfigKey -eq 'minio' -and $url -match '/image/') {
            Add-Fail("upload url still uses image prefix; default oss may not be minio: $url")
        } else {
            Mark-Pass "upload url=$url"
        }

        $dlPath = Join-Path $env:TEMP ("minio_dl_" + [Guid]::NewGuid().ToString('N') + '.bin')
        $httpCode = curl.exe -s -o $dlPath -w '%{http_code}' `
            -H ("Authorization: Bearer " + $token) `
            -H ("clientid: " + $ClientId) `
            ($BaseUrl + '/resource/oss/download/' + $ossId)
        if ("$httpCode" -ne '200') {
            Add-Fail("download http=$httpCode ossId=$ossId")
        } else {
            $body = [Text.Encoding]::UTF8.GetString([IO.File]::ReadAllBytes($dlPath))
            if ($body -notlike "*$marker*") {
                Add-Fail("download content mismatch; expected marker in body")
            } else {
                Mark-Pass "download ossId=$ossId bytes=$($body.Length)"
            }
        }

        if (-not $SkipMysql -and -not [string]::IsNullOrEmpty($env:RPM_MYSQL_PWD)) {
            $env:MYSQL_PWD = $env:RPM_MYSQL_PWD
            try {
                $sql = "SELECT service, file_name FROM sys_oss WHERE oss_id = $ossId;"
                $row = & $Mysql -h $MysqlHost -P $MysqlPort -u $MysqlUser --default-character-set=utf8mb4 `
                    ("--database=$MysqlDb") --batch --skip-column-names -e $sql 2>&1
                if ($LASTEXITCODE -ne 0) {
                    Add-Warn("mysql sys_oss verify exit=$LASTEXITCODE")
                } elseif ([string]::IsNullOrWhiteSpace("$row")) {
                    Add-Fail("sys_oss row not found for ossId=$ossId")
                } else {
                    $parts = "$row".Split("`t")
                    $service = $parts[0]
                    $storedName = if ($parts.Count -ge 2) { $parts[1] } else { '' }
                    if ("$service" -ne $ExpectedDefaultConfigKey) {
                        Add-Fail("sys_oss.service=$service expected $ExpectedDefaultConfigKey")
                    } else {
                        Mark-Pass "sys_oss service=$service file_name=$storedName"
                    }
                }
            } finally {
                Remove-Item Env:\MYSQL_PWD -ErrorAction SilentlyContinue
            }
        }

        Remove-Item $tmpUpload -Force -ErrorAction SilentlyContinue
        Remove-Item $dlPath -Force -ErrorAction SilentlyContinue
    } catch {
        Add-Fail("oss upload/download failed: $($_.Exception.Message)")
    }
}

if (-not $SkipMinioHealth) {
    Test-MinioHealth
} else {
    Write-Step 'Skip MinIO health (-SkipMinioHealth)'
}

if (-not $SkipMinioBrowser) {
    Test-MinioBrowserPath
} else {
    Write-Step 'Skip MinIO browser path (-SkipMinioBrowser)'
}

Test-BackendReachable

if (-not $SkipMysql) {
    Test-OssConfigInMysql
} else {
    Write-Step 'Skip MySQL (-SkipMysql)'
}

Test-OssUploadDownload

Write-Step "Summary: pass=$passCount failed=$($failedChecks.Count) warnings=$($warnChecks.Count) strict=$($Strict.IsPresent)"
if ($failedChecks.Count -gt 0) {
    Write-Host '[minio_accept] failed checks:' -ForegroundColor Red
    foreach ($f in $failedChecks) { Write-Host "  - $f" -ForegroundColor Red }
}
if ($warnChecks.Count -gt 0) {
    Write-Host '[minio_accept] warnings:' -ForegroundColor Yellow
    foreach ($w in $warnChecks) { Write-Host "  - $w" -ForegroundColor Yellow }
}

if ($Strict -and ($failedChecks.Count -gt 0 -or $warnChecks.Count -gt 0)) {
    Write-Step 'Done. exit 1 (strict gate failed).'
    exit 1
}
if ($failedChecks.Count -gt 0) {
    Write-Step 'Done. exit 2 (check failures detected).'
    exit 2
}
Write-Step 'Done. exit 0.'
exit 0
