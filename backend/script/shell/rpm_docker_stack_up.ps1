# RPM Docker 栈一键：预检 -> 打包后端 -> 构建前端 -> compose up
# 在仓库任意目录执行均可（脚本会定位路径）
param(
    [switch]$SkipPreflight,
    [switch]$SkipBuild,
    [switch]$SkipFrontend,
    [switch]$DownFirst
)

$ErrorActionPreference = 'Stop'
$repoRoot = Resolve-Path (Join-Path $PSScriptRoot '..\..\..')  # .../RuoYi-Vue-Plus-5.X (outer)
$backendRoot = Join-Path $repoRoot 'backend'
$frontRoot = Join-Path $repoRoot 'plus-ui-ts'
$stackDir = Join-Path $backendRoot 'docker\rpm-stack'

Write-Host "repoRoot=$repoRoot"
Write-Host "backendRoot=$backendRoot"
Write-Host "frontRoot=$frontRoot"

if (-not $env:JAVA_HOME) {
    $env:JAVA_HOME = 'D:\Jdk\graalvm-jdk-21.0.10+8.1'
}
$env:Path = "$env:JAVA_HOME\bin;" + $env:Path

if (-not (Test-Path (Join-Path $stackDir '.env'))) {
    Copy-Item (Join-Path $stackDir '.env.example') (Join-Path $stackDir '.env')
    Write-Host 'Created docker/rpm-stack/.env from .env.example — review passwords before production use.'
}

if (-not $SkipPreflight) {
    Write-Host '=== Preflight DB sync ==='
    if (-not $env:RPM_MYSQL_PWD) { $env:RPM_MYSQL_PWD = '123456' }
    # 安全整改（2026-08-04）：移除硬编码远程库密码，必须经环境变量注入
    if (-not $env:RPM_REMOTE_MYSQL_PWD) { throw '请先设置环境变量 RPM_REMOTE_MYSQL_PWD（旧硬编码密码已移除）' }
    & (Join-Path $PSScriptRoot 'rpm_docker_preflight_db_sync.ps1') -Strict
    if ($LASTEXITCODE -ne 0) { throw "preflight failed exit=$LASTEXITCODE" }
}

if ($DownFirst) {
    Push-Location $stackDir
    docker compose down --remove-orphans
    Pop-Location
}

if (-not $SkipBuild) {
    Write-Host '=== Maven package ruoyi-admin ==='
    Push-Location $backendRoot
    mvn -pl ruoyi-admin -am -Pprod -DskipTests package
    if ($LASTEXITCODE -ne 0) { Pop-Location; throw 'mvn package failed' }
    Pop-Location
    $jar = Join-Path $backendRoot 'ruoyi-admin\target\ruoyi-admin.jar'
    if (-not (Test-Path $jar)) { throw "jar missing: $jar" }
}

if (-not $SkipFrontend) {
    Write-Host '=== Frontend build:prod ==='
    Push-Location $frontRoot
    if (-not (Test-Path 'node_modules')) { npm install }
    npm run build:prod
    if ($LASTEXITCODE -ne 0) { Pop-Location; throw 'frontend build failed' }
    Pop-Location
    $distSrc = Join-Path $frontRoot 'dist'
    $distDst = Join-Path $stackDir 'dist'
    if (Test-Path $distDst) { Remove-Item $distDst -Recurse -Force }
    Copy-Item $distSrc $distDst -Recurse
    Write-Host "Copied frontend dist -> $distDst"
}

Write-Host '=== docker compose build/up ==='
Push-Location $stackDir
docker compose build
if ($LASTEXITCODE -ne 0) { Pop-Location; throw 'docker compose build failed' }
docker compose up -d
if ($LASTEXITCODE -ne 0) { Pop-Location; throw 'docker compose up failed' }
docker compose ps
Pop-Location

Write-Host ''
Write-Host 'Stack started. Open http://localhost  (API via /prod-api -> :8080)'
Write-Host 'Backend direct: http://localhost:8080'
Write-Host 'HTTPS: place cert/server.crt+key, enable nginx.ssl.conf in docker-compose (see rpm_docker_stack_guide.md INF-01)'
Write-Host 'Logs: docker logs -f rpm-ruoyi-admin'
