# 本机启动 ruoyi-admin，数据源指向远程 172.16.17.102（验证全量同步后库可用）
param(
    [string]$JavaHome = 'D:\Jdk\graalvm-jdk-21.0.10+8.1',
    [string]$RemoteHost = '172.16.17.102',
    [string]$RemotePwd = $env:RPM_REMOTE_MYSQL_PWD,
    [string]$MainDb = 'base_hk_project_v2',
    [string]$SlaveDb = 'rpm_research_project',
    [string]$Profile = 'dev',
    [string]$RedisHost = '172.16.17.102',
    [string]$RedisPassword = 'Hky*2103',
    [int]$Port = 8080
)

if (-not $RemotePwd) { $RemotePwd = 'Hky*2103' }

$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
$jar = Join-Path $repoRoot 'ruoyi-admin\target\ruoyi-admin.jar'
if (-not (Test-Path $jar)) { throw "jar missing: $jar (mvn -pl ruoyi-admin -am package -DskipTests)" }
if (-not (Test-Path $JavaHome)) { throw "JAVA_HOME missing: $JavaHome" }

$env:JAVA_HOME = $JavaHome
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"

$masterUrl = "jdbc:mysql://${RemoteHost}:3306/${MainDb}?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true"
$slaveUrl = "jdbc:mysql://${RemoteHost}:3306/${SlaveDb}?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true"

Write-Host "Starting ruoyi-admin profile=$Profile -> DB $RemoteHost ($MainDb + $SlaveDb), redis=$RedisHost" -ForegroundColor Cyan
& java -jar $jar `
    "--spring.profiles.active=$Profile" `
    "--server.port=$Port" `
    "--spring.datasource.dynamic.datasource.master.url=$masterUrl" `
    '--spring.datasource.dynamic.datasource.master.username=root' `
    "--spring.datasource.dynamic.datasource.master.password=$RemotePwd" `
    "--spring.datasource.dynamic.datasource.slave.url=$slaveUrl" `
    '--spring.datasource.dynamic.datasource.slave.username=root' `
    "--spring.datasource.dynamic.datasource.slave.password=$RemotePwd" `
    "--spring.data.redis.host=$RedisHost" `
    "--spring.data.redis.password=$RedisPassword"
