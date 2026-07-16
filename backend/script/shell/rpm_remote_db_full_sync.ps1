# 全量同步：本机主从库 -> 远程 base_hk_project_v2 + rpm_research_project（结构+数据）
param(
    [string]$RemoteHost = '172.16.17.102',
    [string]$RemoteUser = 'root',
    [string]$RemotePwd = $env:RPM_REMOTE_MYSQL_PWD,
    [string]$LocalPwd = $env:RPM_MYSQL_PWD,
    [string]$LocalMainDb = 'ry_vue_5.x',
    [string]$LocalSlaveDb = 'rpm_research_project',
    [string]$RemoteMainDb = 'base_hk_project_v2',
    [string]$RemoteSlaveDb = 'rpm_research_project',
    [string]$MysqlBin = 'C:\mysql\bin',
    [string]$DumpDir = (Join-Path $env:TEMP 'rpm_full_sync_dump')
)

if (-not $RemotePwd) { throw 'Set RPM_REMOTE_MYSQL_PWD (remote MySQL password).' }
if (-not $LocalPwd) { $LocalPwd = '123456' }

$mysql = Join-Path $MysqlBin 'mysql.exe'
$mysqldump = Join-Path $MysqlBin 'mysqldump.exe'
if (-not (Test-Path $mysql)) { $mysql = 'mysql'; $mysqldump = 'mysqldump' }

New-Item -ItemType Directory -Force -Path $DumpDir | Out-Null

function Invoke-Dump {
    param([string]$HostName, [string]$Pwd, [string]$Db, [string]$OutFile)
    $env:MYSQL_PWD = $Pwd
    $args = @(
        "--host=$HostName", '-uroot',
        '--default-character-set=utf8mb4', '--single-transaction',
        '--routines', '--triggers', '--set-gtid-purged=OFF',
        '--no-create-db', '--add-drop-table',
        "--result-file=$OutFile",
        $Db
    )
    & $mysqldump @args
    if ($LASTEXITCODE -ne 0) { throw "mysqldump failed for $Db exit=$LASTEXITCODE" }
    Write-Host "  dumped $Db -> $OutFile ($((Get-Item $OutFile).Length) bytes)" -ForegroundColor Green
}

function Convert-SqlForMysql57 {
    param([string]$InFile, [string]$OutFile)
    $text = [System.IO.File]::ReadAllText($InFile, [System.Text.UTF8Encoding]::new($false))
    $text = $text.Replace('utf8mb4_0900_ai_ci', 'utf8mb4_general_ci')
    $text = $text.Replace('utf8mb4_0900_as_ci', 'utf8mb4_general_ci')
    $text = $text.Replace('utf8mb4_0900_as_cs', 'utf8mb4_general_ci')
    $text = [regex]::Replace($text, '\s+DEFAULT ENCRYPTION=''N''', '')
    $text = [regex]::Replace($text, '/\*!80000[^*]*\*/', '')
    [System.IO.File]::WriteAllText($OutFile, $text, [System.Text.UTF8Encoding]::new($false))
}

function Invoke-Import {
    param([string]$HostName, [string]$Pwd, [string]$Db, [string]$InFile)
    $prepared = "$InFile.mysql57.sql"
    Convert-SqlForMysql57 -InFile $InFile -OutFile $prepared
    $env:MYSQL_PWD = $Pwd
    $cmd = "chcp 65001>nul && `"$mysql`" --host=$HostName -uroot --default-character-set=utf8mb4 --force $Db < `"$prepared`""
    $out = cmd /c $cmd 2>&1 | Out-String
    $errs = ($out -split "`n" | Where-Object { $_ -match 'ERROR' -and $_ -notmatch 'already exists' })
    if ($errs.Count -gt 0) {
        $errs | Select-Object -First 8 | ForEach-Object { Write-Host $_ -ForegroundColor Yellow }
        throw "import failed for $Db on $HostName"
    }
    Write-Host "  imported -> $Db on $HostName" -ForegroundColor Green
}

Write-Host "=== RPM full DB sync (local -> $RemoteHost) ===" -ForegroundColor Cyan
Write-Host "Main: $LocalMainDb -> $RemoteMainDb"
Write-Host "Slave: $LocalSlaveDb -> $RemoteSlaveDb"

$mainDump = Join-Path $DumpDir 'main_full.sql'
$slaveDump = Join-Path $DumpDir 'slave_full.sql'

Write-Host "`n[1/4] Dump local main..." -ForegroundColor Cyan
Invoke-Dump -HostName '127.0.0.1' -Pwd $LocalPwd -Db $LocalMainDb -OutFile $mainDump

Write-Host "`n[2/4] Dump local slave..." -ForegroundColor Cyan
Invoke-Dump -HostName '127.0.0.1' -Pwd $LocalPwd -Db $LocalSlaveDb -OutFile $slaveDump

Write-Host "`n[3/4] Import remote main ($RemoteMainDb)..." -ForegroundColor Cyan
Invoke-Import -HostName $RemoteHost -Pwd $RemotePwd -Db $RemoteMainDb -InFile $mainDump

Write-Host "`n[4/4] Import remote slave ($RemoteSlaveDb)..." -ForegroundColor Cyan
Invoke-Import -HostName $RemoteHost -Pwd $RemotePwd -Db $RemoteSlaveDb -InFile $slaveDump

Write-Host "`n-- Verify --" -ForegroundColor Cyan
$env:MYSQL_PWD = $LocalPwd
$localP = & $mysql --host=127.0.0.1 -uroot -N $LocalSlaveDb -e 'SELECT COUNT(*) FROM rpm_project;'
$localM = & $mysql --host=127.0.0.1 -uroot -N $LocalMainDb -e "SELECT COUNT(*) FROM sys_menu WHERE perms LIKE 'rpm:%';"
$localTables = & $mysql --host=127.0.0.1 -uroot -N -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='$LocalSlaveDb';"
$env:MYSQL_PWD = $RemotePwd
$remoteP = & $mysql --host=$RemoteHost -uroot -N $RemoteSlaveDb -e 'SELECT COUNT(*) FROM rpm_project;'
$remoteM = & $mysql --host=$RemoteHost -uroot -N $RemoteMainDb -e "SELECT COUNT(*) FROM sys_menu WHERE perms LIKE 'rpm:%';"
$remoteTables = & $mysql --host=$RemoteHost -uroot -N -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='$RemoteSlaveDb';"

Write-Host "rpm_project:  local=$localP remote=$remoteP"
Write-Host "rpm menus:    local=$localM remote=$remoteM"
Write-Host "slave tables: local=$localTables remote=$remoteTables"

if (-not ($localP -match '^\d+$') -or -not ($remoteP -match '^\d+$')) {
    Write-Host "VERIFY FAILED: cannot read rpm_project counts" -ForegroundColor Red
    exit 1
}
if ($localP -ne $remoteP -or $localM -ne $remoteM -or $localTables -ne $remoteTables) {
    Write-Host "VERIFY MISMATCH" -ForegroundColor Red
    exit 1
}
Write-Host "FULL SYNC OK" -ForegroundColor Green
exit 0
