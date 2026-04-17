<#
.SYNOPSIS
  RPM / 工作流联调便捷自检（本机）：探测后端是否可访问，并可选在主库执行只读 SQL。

.DESCRIPTION
  - 默认探测 GET /auth/code（与交接文档「运行验证」一致，无需登录）。
  - 可选：对主库查询 flow_definition 中 rpm_* 流程是否发布（只读）。
  - 密码建议用环境变量 RPM_MYSQL_PWD 传入，避免出现在命令行历史。

.EXAMPLE
  .\rpm_quick_selftest.ps1

.EXAMPLE
  $env:RPM_MYSQL_PWD = '123456'; .\rpm_quick_selftest.ps1 -BaseUrl 'http://127.0.0.1:8080' -MysqlDb 'ry_vue_5.x'
#>
param(
    [string] $BaseUrl = 'http://127.0.0.1:8080',
    [switch] $SkipHttp,
    [string] $Mysql = 'mysql',
    [string] $MysqlHost = '127.0.0.1',
    [int] $MysqlPort = 3306,
    [string] $MysqlUser = 'root',
    [string] $MysqlDb = 'ry_vue_5.x',
    [switch] $SkipMysql
)

$ErrorActionPreference = 'Continue'

function Write-Step($msg) {
    Write-Host "[rpm_selftest] $msg" -ForegroundColor Cyan
}

if (-not $SkipHttp) {
    Write-Step "HTTP: $BaseUrl/auth/code"
    try {
        $resp = Invoke-WebRequest -Uri "$BaseUrl/auth/code" -UseBasicParsing -TimeoutSec 8
        Write-Host "  OK status=$($resp.StatusCode)" -ForegroundColor Green
    } catch {
        Write-Host "  FAIL: $_" -ForegroundColor Yellow
        Write-Host '  hint: start ruoyi-admin first; port often 8080 (see application.yml / application-dev.yml)' -ForegroundColor DarkGray
    }
} else {
    Write-Step "Skip HTTP (-SkipHttp)"
}

if (-not $SkipMysql) {
    $pwd = $env:RPM_MYSQL_PWD
    if ([string]::IsNullOrEmpty($pwd)) {
        Write-Step 'Skip MySQL (set env RPM_MYSQL_PWD to query flow_definition for rpm_* )'
    } else {
        Write-Step "MySQL read-only: $MysqlHost`:$MysqlPort / $MysqlDb"
        $env:MYSQL_PWD = $pwd
        $sql = 'SELECT flow_code, version, is_publish FROM flow_definition WHERE flow_code LIKE ''rpm_%'' AND IFNULL(del_flag,''0'')=''0'' ORDER BY flow_code;'
        try {
            & $Mysql -h $MysqlHost -P $MysqlPort -u $MysqlUser --default-character-set=utf8mb4 -D $MysqlDb -e $sql 2>&1
            if ($LASTEXITCODE -ne 0) { Write-Host "  mysql exit code: $LASTEXITCODE" -ForegroundColor Yellow }
        } catch {
            Write-Host "  FAIL: $_" -ForegroundColor Yellow
        } finally {
            Remove-Item Env:\MYSQL_PWD -ErrorAction SilentlyContinue
        }
    }
} else {
    Write-Step "Skip MySQL (-SkipMysql)"
}

Write-Step "Done."
