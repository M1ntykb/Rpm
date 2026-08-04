# 本机启动 ruoyi-admin（dev）：Redis 切 127.0.0.1，口令与 application-dev.yml 一致
param(
    [string] $JavaHome = 'D:\Jdk\graalvm-jdk-21.0.10+8.1',
    [string] $RedisCli = 'D:\Redis\redis-cli.exe',
    # 安全整改（2026-08-04）：移除硬编码密码，与 application-dev.yml 一致走 RPM_REDIS_PASSWORD
    [string] $RedisPassword = $env:RPM_REDIS_PASSWORD,
    [string] $Profile = 'dev'
)

$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
Set-Location $repoRoot

if (-not (Test-Path $JavaHome)) {
    Write-Host "FAIL: JAVA_HOME not found: $JavaHome" -ForegroundColor Red
    exit 1
}
$env:JAVA_HOME = $JavaHome
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"

$jar = Join-Path $repoRoot 'ruoyi-admin\target\ruoyi-admin.jar'
if (-not (Test-Path $jar)) {
    Write-Host "FAIL: jar not found. Run: mvn -pl ruoyi-admin -am package -DskipTests" -ForegroundColor Red
    exit 1
}

if (Test-Path $RedisCli) {
    $ping = & $RedisCli ping 2>$null
    if ($ping -eq 'PONG') {
        & $RedisCli CONFIG SET requirepass $RedisPassword | Out-Null
        Write-Host "OK local Redis requirepass aligned with dev.yml" -ForegroundColor Green
    } else {
        $authPing = & $RedisCli -a $RedisPassword ping 2>$null
        if ($authPing -ne 'PONG') {
            Write-Host "WARN: local Redis not reachable via $RedisCli; start Redis service or fix path" -ForegroundColor Yellow
        }
    }
} else {
    Write-Host "WARN: redis-cli not found at $RedisCli; ensure local Redis password matches dev.yml" -ForegroundColor Yellow
}

Write-Host "Starting ruoyi-admin (profile=$Profile, redis=127.0.0.1)..." -ForegroundColor Cyan
& java -jar $jar "--spring.profiles.active=$Profile" '--spring.data.redis.host=127.0.0.1'
