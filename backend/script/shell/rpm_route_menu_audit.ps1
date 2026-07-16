# RPM 前端路由与 sys_menu 对照审计（只读）
# 从 plus-ui-ts/src/views/rpm 提取 router.push path，与主库 sys_menu 样本比对。
param(
    [string] $Mysql = 'mysql',
    [string] $MysqlHost = '127.0.0.1',
    [int] $MysqlPort = 3306,
    [string] $MysqlUser = 'root',
    [string] $MysqlDb = 'ry_vue_5.x'
)

$ErrorActionPreference = 'Stop'
$repoRoot = Resolve-Path (Join-Path (Split-Path -Parent $MyInvocation.MyCommand.Path) '..\..')
$viewsRoot = Join-Path (Split-Path -Parent $repoRoot) 'plus-ui-ts\src\views\rpm'
if (-not (Test-Path $viewsRoot)) {
    $viewsRoot = Join-Path $repoRoot 'plus-ui-ts\src\views\rpm'
}
$viewsRoot = Resolve-Path $viewsRoot

if (-not (Test-Path $viewsRoot)) {
    Write-Host "WARN: views root not found: $viewsRoot" -ForegroundColor Yellow
    exit 0
}

$paths = New-Object System.Collections.Generic.HashSet[string]
Get-ChildItem -Path $viewsRoot -Recurse -Filter '*.vue' | ForEach-Object {
    $content = Get-Content -LiteralPath $_.FullName -Raw -Encoding UTF8
    [regex]::Matches($content, "router\.push\(\s*\{\s*path:\s*'(/rpm/[^']+)'") | ForEach-Object {
        [void]$paths.Add($_.Groups[1].Value)
    }
    [regex]::Matches($content, "router\.push\('(/rpm/[^']+)'\)") | ForEach-Object {
        [void]$paths.Add($_.Groups[1].Value)
    }
}

Write-Host "[rpm_route_menu_audit] router.push paths in views/rpm ($($paths.Count)):" -ForegroundColor Cyan
$paths | Sort-Object | ForEach-Object { Write-Host "  $_" }

$pwdEnv = $env:RPM_MYSQL_PWD
if ([string]::IsNullOrWhiteSpace($pwdEnv)) {
    Write-Host "`nSkip DB compare (RPM_MYSQL_PWD empty). Set password to compare with sys_menu." -ForegroundColor Yellow
    exit 0
}

$sql = @"
SELECT DISTINCT route_path FROM (
  SELECT CONCAT('/', p.path, '/', m.path) AS route_path
  FROM sys_menu m
  JOIN sys_menu p ON m.parent_id = p.menu_id
  WHERE p.path IN ('rpm', 'funding') AND m.menu_type = 'C' AND IFNULL(m.status,'0')='0'
  UNION
  SELECT CONCAT('/', p.path, '/', m.path, '/', c.path) AS route_path
  FROM sys_menu c
  JOIN sys_menu m ON c.parent_id = m.menu_id
  JOIN sys_menu p ON m.parent_id = p.menu_id
  WHERE p.path IN ('rpm', 'funding') AND c.menu_type = 'C' AND IFNULL(c.status,'0')='0'
) t WHERE route_path IS NOT NULL;
"@

$menuPaths = New-Object System.Collections.Generic.HashSet[string]
$prevEap = $ErrorActionPreference
$ErrorActionPreference = 'Continue'
try {
    $raw = & $Mysql -h $MysqlHost -P $MysqlPort -u $MysqlUser "-p$pwdEnv" --default-character-set=utf8mb4 $MysqlDb -N -e $sql 2>&1
    foreach ($line in @($raw)) {
        $s = "$line"
        if ($s -match 'Warning|ERROR') { continue }
        $t = $s.Trim()
        if ($t) { [void]$menuPaths.Add($t) }
    }
} finally {
    $ErrorActionPreference = $prevEap
}
if ($menuPaths.Count -eq 0) {
    Write-Host "WARN: no menu paths from DB; skip compare." -ForegroundColor Yellow
    exit 0
}

Write-Host "`n[rpm_route_menu_audit] sys_menu full paths ($($menuPaths.Count)):" -ForegroundColor Cyan
$menuPaths | Sort-Object | ForEach-Object { Write-Host "  $_" }

$fail = 0
foreach ($p in ($paths | Sort-Object)) {
    if (-not $menuPaths.Contains($p)) {
        Write-Host "WARN not in sys_menu sample: $p" -ForegroundColor Yellow
        $fail++
    }
}

if ($fail -gt 0) {
    Write-Host "`n[rpm_route_menu_audit] $fail path(s) need manual review (nested menus may differ)." -ForegroundColor Yellow
    exit 0
}
Write-Host "`n[rpm_route_menu_audit] all router paths matched menu sample." -ForegroundColor Green
exit 0
