# RPM-EPIC-MTWF：多租户 × Warm-Flow 冒烟（SQL 门禁 + HTTP 租户隔离）
param(
    [string] $BaseUrl = 'http://127.0.0.1:8080',
    [string] $ClientId = 'e5cd7e4891bf95d1d19206ce24a7b32e',
    [string] $TenantId = '000000',
    [string] $Username = 'admin',
    [string] $Password = '123456',
    [string] $Mysql = 'mysql',
    [string] $MysqlHost = '127.0.0.1',
    [int] $MysqlPort = 3306,
    [string] $MysqlUser = 'root',
    [string] $MysqlDb = 'ry_vue_5.x',
    [switch] $SkipMysql,
    [switch] $DryRun
)

$ErrorActionPreference = 'Stop'
$scriptRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$repoRoot = Resolve-Path (Join-Path $scriptRoot '..\..')
$sqlPath = Join-Path $repoRoot 'script\sql\rpm_inspection_mtwf_tenant_flow.sql'
$script:RpmHttpUserAgent = 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36'
$expectedFlows = @('rpm_project_approval', 'rpm_project_status_request', 'rpm_project_change')

function Get-AccessToken {
    $body = @{
        clientId  = $ClientId
        grantType = 'password'
        tenantId  = $TenantId
        username  = $Username
        password  = $Password
    } | ConvertTo-Json -Compress
    $resp = Invoke-RestMethod -Uri "$BaseUrl/auth/login" -Method Post -Headers @{ 'User-Agent' = $script:RpmHttpUserAgent } -ContentType 'application/json;charset=UTF-8' -Body $body -TimeoutSec 30
    if ($resp.code -ne 200) {
        throw "login failed code=$($resp.code) msg=$($resp.msg)"
    }
    return [string]$resp.data.access_token
}

Write-Host "[rpm_mtwf_tenant_flow_smoke] tenantId=$TenantId" -ForegroundColor Cyan

if (-not $SkipMysql) {
    if (-not $env:RPM_MYSQL_PWD) {
        Write-Host "FAIL RPM_MYSQL_PWD not set" -ForegroundColor Red
        exit 1
    }
    if ($DryRun) {
        Write-Host "OK [dry-run] would execute $sqlPath" -ForegroundColor DarkGray
    } else {
        if (-not (Test-Path $sqlPath)) {
            Write-Host "FAIL sql not found: $sqlPath" -ForegroundColor Red
            exit 1
        }
        $env:MYSQL_PWD = $env:RPM_MYSQL_PWD
        try {
            $mysqlOut = & $Mysql -h $MysqlHost -P $MysqlPort -u $MysqlUser --default-character-set=utf8mb4 ("--database=$MysqlDb") -e ("source " + $sqlPath) 2>&1
        } finally {
            Remove-Item Env:\MYSQL_PWD -ErrorAction SilentlyContinue
        }
        if ($LASTEXITCODE -ne 0) {
            Write-Host "FAIL mysql source exit=$LASTEXITCODE" -ForegroundColor Red
            if ($mysqlOut) { Write-Host $mysqlOut }
            exit 1
        }
        $gateFails = @($mysqlOut | Select-String -Pattern 'gate_mtwf_\w+\s+\S+\s+FAIL')
        if ($gateFails.Count -gt 0) {
            Write-Host "FAIL SQL gate(s):" -ForegroundColor Red
            $gateFails | ForEach-Object { Write-Host "  $_" -ForegroundColor Red }
            exit 1
        }
        Write-Host "OK SQL gates gate_mtwf_tenant_rpm_flows + gate_mtwf_node_tenant_match PASS"
    }
}

if ($DryRun) {
    Write-Host "OK [dry-run] would GET /workflow/definition/list for tenant $TenantId" -ForegroundColor DarkGray
    Write-Host "[rpm_mtwf_tenant_flow_smoke] all OK (dry-run)" -ForegroundColor Green
    exit 0
}

$tok = Get-AccessToken
$h = @{ Authorization = "Bearer $tok"; clientid = $ClientId; 'User-Agent' = $script:RpmHttpUserAgent }
$listResp = Invoke-RestMethod -Uri "$BaseUrl/workflow/definition/list?pageNum=1&pageSize=100" -Headers $h -TimeoutSec 30
if ($listResp.code -ne 200) {
    Write-Host "FAIL GET workflow/definition/list code=$($listResp.code) msg=$($listResp.msg)" -ForegroundColor Red
    exit 1
}
$rows = @($listResp.rows)
$rpmRows = @($rows | Where-Object { $expectedFlows -contains $_.flowCode })
if ($rpmRows.Count -lt 3) {
    Write-Host "FAIL expected >=3 rpm_* published flows in tenant context got=$($rpmRows.Count)" -ForegroundColor Red
    exit 1
}
foreach ($row in $rpmRows) {
    if ($row.tenantId -and $row.tenantId -ne $TenantId) {
        Write-Host "FAIL flow $($row.flowCode) tenantId=$($row.tenantId) expected $TenantId" -ForegroundColor Red
        exit 1
    }
}
$codes = ($rpmRows | ForEach-Object { $_.flowCode }) -join ','
Write-Host "OK GET workflow/definition/list rpmFlows=$($rpmRows.Count) codes=$codes tenantId=$TenantId"
Write-Host "[rpm_mtwf_tenant_flow_smoke] all OK" -ForegroundColor Green
exit 0
