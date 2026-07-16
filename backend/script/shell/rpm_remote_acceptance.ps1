# 远程 RPM 联调验收（HTTP 指向 172.16.17.102:8080；MySQL 巡检走远程主从库）
param(
    [string]$BaseUrl = 'http://172.16.17.102:8080',
    [string]$RemoteHost = '172.16.17.102',
    [string]$MainDb = 'base_hk_project_v2',
    [string]$SlaveDb = 'rpm_research_project',
    [long]$InProgressProjectId = 490003,
    [switch]$SkipE2e,
    [switch]$DryRun
)

$scriptRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
if (-not $env:RPM_REMOTE_MYSQL_PWD) { throw 'Set RPM_REMOTE_MYSQL_PWD (remote MySQL password).' }
$env:RPM_MYSQL_PWD = $env:RPM_REMOTE_MYSQL_PWD

& (Join-Path $scriptRoot 'rpm_remote_post_sync_check.ps1') -RemoteHost $RemoteHost -MainDb $MainDb -SlaveDb $SlaveDb -BaseUrl $BaseUrl -Strict
if ($LASTEXITCODE -ne 0) {
    Write-Host '[rpm_remote_acceptance] post-sync check failed; fix remote app config/restart before HTTP acceptance' -ForegroundColor Red
    exit $LASTEXITCODE
}

& (Join-Path $scriptRoot 'rpm_integration_acceptance.ps1') `
    -BaseUrl $BaseUrl `
    -MysqlHost $RemoteHost `
    -MysqlDb $MainDb `
    -SlaveDb $SlaveDb `
    -InProgressProjectId $InProgressProjectId `
    -SkipP0Guard:$false `
    -DryRun:$DryRun `
    -SkipE2e:$SkipE2e

exit $LASTEXITCODE
