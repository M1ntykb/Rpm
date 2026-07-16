# 远程兼容修复：克隆 base_hk_project_v2 -> ry_vue_5.x，并为本机应用对齐 root@localhost 口令（旧 prod 默认 123456）
param(
    [string]$RemoteHost = '172.16.17.102',
    [string]$RemotePwd = $env:RPM_REMOTE_MYSQL_PWD,
    [string]$SourceDb = 'base_hk_project_v2',
    [string]$CompatDb = 'ry_vue_5.x',
    [string]$AppLocalPwd = '123456',
    [string]$MysqlBin = 'C:\mysql\bin',
    [string]$DumpDir = (Join-Path $env:TEMP 'rpm_compat_dump')
)

if (-not $RemotePwd) { throw 'Set RPM_REMOTE_MYSQL_PWD.' }

$mysql = Join-Path $MysqlBin 'mysql.exe'
$mysqldump = Join-Path $MysqlBin 'mysqldump.exe'
if (-not (Test-Path $mysql)) { $mysql = 'mysql'; $mysqldump = 'mysqldump' }

New-Item -ItemType Directory -Force -Path $DumpDir | Out-Null
$dumpFile = Join-Path $DumpDir 'compat_main.sql'
$prepared = "$dumpFile.mysql57.sql"

Write-Host "=== rpm_remote_db_compat_fix ($RemoteHost) ===" -ForegroundColor Cyan

$env:MYSQL_PWD = $RemotePwd
& $mysql --host=$RemoteHost -uroot -e "CREATE DATABASE IF NOT EXISTS ``$CompatDb`` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;"
if ($LASTEXITCODE -ne 0) { throw 'CREATE DATABASE failed' }

$env:MYSQL_PWD = $RemotePwd
& $mysqldump --host=$RemoteHost -uroot --default-character-set=utf8mb4 --single-transaction `
    --routines --triggers --set-gtid-purged=OFF --no-create-db --add-drop-table `
    "--result-file=$dumpFile" $SourceDb
if ($LASTEXITCODE -ne 0) { throw 'mysqldump failed' }

$text = [System.IO.File]::ReadAllText($dumpFile, [System.Text.UTF8Encoding]::new($false))
$text = $text.Replace('utf8mb4_0900_ai_ci', 'utf8mb4_general_ci')
[System.IO.File]::WriteAllText($prepared, $text, [System.Text.UTF8Encoding]::new($false))

$env:MYSQL_PWD = $RemotePwd
$cmd = "chcp 65001>nul && `"$mysql`" --host=$RemoteHost -uroot --default-character-set=utf8mb4 --force $CompatDb < `"$prepared`""
$out = cmd /c $cmd 2>&1 | Out-String
if ($out -match 'ERROR(?!.*already exists)') {
    ($out -split "`n" | Where-Object { $_ -match 'ERROR' } | Select-Object -First 5) | ForEach-Object { Write-Host $_ -ForegroundColor Yellow }
}

$env:MYSQL_PWD = $RemotePwd
& $mysql --host=$RemoteHost -uroot -e "ALTER USER 'root'@'localhost' IDENTIFIED BY '$AppLocalPwd'; FLUSH PRIVILEGES;"
if ($LASTEXITCODE -ne 0) { throw 'ALTER USER root@localhost failed' }

$tables = & $mysql --host=$RemoteHost -uroot -N -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='$CompatDb';"
$menus = & $mysql --host=$RemoteHost -uroot -N -e "SELECT COUNT(*) FROM ``$CompatDb``.``sys_menu`` WHERE perms LIKE 'rpm:%';"
Write-Host "compat db tables=$tables rpm_menus=$menus" -ForegroundColor Green
Write-Host "root@localhost password set to $AppLocalPwd (root@% unchanged for remote admin)" -ForegroundColor Green
Write-Host "COMPAT FIX OK" -ForegroundColor Green
exit 0
