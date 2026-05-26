<#
.SYNOPSIS
  一键启动本机 MinIO 与 plus-ui-ts 前端开发服务。

.DESCRIPTION
  - MinIO：使用 F:\Minio\minio.exe，数据目录 F:\Minio（与现有 rpm 桶一致）
  - 前端：在 plus-ui-ts 目录执行 npm run dev（默认端口见 .env.development 的 VITE_APP_PORT，一般为 80）
  - 后端 ruoyi-admin 需单独启动（见 rpm_start_admin_local.ps1 或 IDEA）

.EXAMPLE
  .\script\shell\rpm_start_minio_vue.ps1

.EXAMPLE
  .\script\shell\rpm_start_minio_vue.ps1 -MinioOnly

.EXAMPLE
  .\script\shell\rpm_start_minio_vue.ps1 -VueOnly -VuePort 5173
#>
param(
    [string] $MinioRoot = 'F:\Minio',
    [string] $MinioExe = '',
    [string] $MinioDataDir = '',
    [int]    $MinioPort = 9000,
    [string] $VueRoot = 'F:\Code\RuoYi-Vue-Plus-5.X\plus-ui-ts',
    [int]    $VuePort = 80,
    [int]    $WaitSeconds = 90,
    [switch] $MinioOnly,
    [switch] $VueOnly,
    [switch] $VueInCurrentWindow
)

$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

if ([string]::IsNullOrWhiteSpace($MinioExe)) {
    $MinioExe = Join-Path $MinioRoot 'minio.exe'
}
if ([string]::IsNullOrWhiteSpace($MinioDataDir)) {
    $MinioDataDir = $MinioRoot
}

function Write-Step($m) { Write-Host "[rpm_dev] $m" -ForegroundColor Cyan }

function Test-TcpPort([int] $port) {
    try {
        return (Test-NetConnection -ComputerName 127.0.0.1 -Port $port -WarningAction SilentlyContinue).TcpTestSucceeded
    } catch {
        return $false
    }
}

function Wait-Port([int] $port, [string] $label) {
    $deadline = (Get-Date).AddSeconds($WaitSeconds)
    while ((Get-Date) -lt $deadline) {
        if (Test-TcpPort $port) {
            Write-Step "$label ready on 127.0.0.1:$port"
            return $true
        }
        Start-Sleep -Seconds 2
    }
    Write-Host "WARN: $label not listening on port $port within ${WaitSeconds}s" -ForegroundColor Yellow
    return $false
}

function Start-MinioServer {
    if (-not (Test-Path $MinioExe)) {
        throw "MinIO executable not found: $MinioExe"
    }
    if (Test-TcpPort $MinioPort) {
        Write-Step "MinIO already listening on $MinioPort (skip start)"
        return
    }
    $outLog = Join-Path $MinioRoot 'minio-server.out.log'
    $errLog = Join-Path $MinioRoot 'minio-server.err.log'
    Write-Step "Starting MinIO: $MinioExe server $MinioDataDir"
    Start-Process -FilePath $MinioExe `
        -ArgumentList @('server', $MinioDataDir) `
        -WorkingDirectory $MinioRoot `
        -RedirectStandardOutput $outLog `
        -RedirectStandardError $errLog `
        -WindowStyle Hidden | Out-Null
    Wait-Port $MinioPort 'MinIO' | Out-Null
    Write-Host "  MinIO API: http://127.0.0.1:$MinioPort" -ForegroundColor Green
    Write-Host "  Logs: $outLog" -ForegroundColor DarkGray
}

function Start-VueDevServer {
    if (-not (Test-Path $VueRoot)) {
        throw "Vue project not found: $VueRoot"
    }
    if (-not (Test-Path (Join-Path $VueRoot 'package.json'))) {
        throw "package.json missing under $VueRoot"
    }
    if (Test-TcpPort $VuePort) {
        Write-Step "Vue dev port $VuePort already in use (skip start; may already be running)"
        Write-Host "  UI: http://127.0.0.1:$VuePort" -ForegroundColor Green
        return
    }
    if (-not (Test-Path (Join-Path $VueRoot 'node_modules'))) {
        Write-Host "WARN: node_modules missing. Run once: cd `"$VueRoot`"; npm install" -ForegroundColor Yellow
    }
    $npm = Get-Command npm -ErrorAction SilentlyContinue
    if (-not $npm) {
        throw 'npm not found in PATH. Install Node.js first.'
    }

    Write-Step "Starting Vue dev server in $VueRoot (npm run dev, port $VuePort)"
    if ($VueInCurrentWindow) {
        Push-Location $VueRoot
        try {
            npm run dev
        } finally {
            Pop-Location
        }
        return
    }

    $vueCmd = @"
Set-Location -LiteralPath '$VueRoot'
Write-Host '>>> npm run dev --port $VuePort' -ForegroundColor Cyan
npm run dev -- --port $VuePort
"@
    Start-Process -FilePath 'powershell.exe' `
        -ArgumentList @('-NoExit', '-NoProfile', '-ExecutionPolicy', 'Bypass', '-Command', $vueCmd) `
        -WorkingDirectory $VueRoot | Out-Null

    Wait-Port $VuePort 'Vue' | Out-Null
    Write-Host "  UI: http://127.0.0.1:$VuePort  (proxy -> http://127.0.0.1:8080)" -ForegroundColor Green
}

try {
    Write-Step '=== RPM local dev: MinIO + Vue ==='
    if (-not $VueOnly) {
        Start-MinioServer
    }
    if (-not $MinioOnly) {
        Start-VueDevServer
    }
    Write-Step '=== Done ==='
    if (-not $MinioOnly) {
        Write-Host 'Ensure ruoyi-admin is running on :8080 for API (dev profile).' -ForegroundColor DarkGray
    }
} catch {
    Write-Host "FAIL: $($_.Exception.Message)" -ForegroundColor Red
    exit 1
}
