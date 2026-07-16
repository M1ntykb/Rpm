#Requires -Version 5.1
<#
.SYNOPSIS
  启动 / 停止 / 检查 Unlimited-OCR GPU 侧车（vLLM Docker）。

.EXAMPLE
  .\script\shell\rpm_unlimited_ocr_sidecar.ps1 -Action start
  .\script\shell\rpm_unlimited_ocr_sidecar.ps1 -Action status
  .\script\shell\rpm_unlimited_ocr_sidecar.ps1 -Action stop

  侧车就绪后启动后端：
  java -jar ruoyi-admin\target\ruoyi-admin.jar --spring.profiles.active=dev,gpu
#>
param(
    [ValidateSet('start', 'stop', 'status', 'restart')]
    [string] $Action = 'status',
    [string] $RepoRoot = '',
    [int] $WaitSeconds = 180
)

$ErrorActionPreference = 'Stop'

if ([string]::IsNullOrWhiteSpace($RepoRoot)) {
    $RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
}

$ComposeFile = Join-Path $RepoRoot 'docker\unlimited-ocr\docker-compose.gpu.yml'
$HealthUrl = 'http://127.0.0.1:10000/health'
$ModelsUrl = 'http://127.0.0.1:10000/v1/models'

function Test-SidecarHealth {
    try {
        $resp = Invoke-WebRequest -Uri $HealthUrl -UseBasicParsing -TimeoutSec 5
        if ($resp.StatusCode -ge 200 -and $resp.StatusCode -lt 300) { return $true }
    } catch {
        try {
            $resp = Invoke-WebRequest -Uri $ModelsUrl -UseBasicParsing -TimeoutSec 5
            return ($resp.StatusCode -ge 200 -and $resp.StatusCode -lt 300)
        } catch {
            return $false
        }
    }
    return $false
}

function Wait-SidecarReady {
    param([int] $TimeoutSec = 180)
    $deadline = (Get-Date).AddSeconds($TimeoutSec)
    while ((Get-Date) -lt $deadline) {
        if (Test-SidecarHealth) {
            Write-Host "[OK] Unlimited-OCR sidecar is healthy at $HealthUrl"
            return $true
        }
        Start-Sleep -Seconds 5
        Write-Host "Waiting for GPU sidecar..."
    }
    Write-Warning "Sidecar not healthy within ${TimeoutSec}s. Check: docker logs rpm-unlimited-ocr"
    return $false
}

if (-not (Test-Path $ComposeFile)) {
    throw "Compose file not found: $ComposeFile"
}

Push-Location $RepoRoot
try {
    switch ($Action) {
        'start' {
            Write-Host "Starting Unlimited-OCR GPU sidecar..."
            docker compose -f $ComposeFile up -d
            if (-not (Wait-SidecarReady -TimeoutSec $WaitSeconds)) { exit 1 }
            Write-Host ""
            Write-Host "Next: start ruoyi-admin with profile dev,gpu"
            Write-Host "  mvn -pl ruoyi-admin -am package -DskipTests"
            Write-Host "  java -jar ruoyi-admin\target\ruoyi-admin.jar --spring.profiles.active=dev,gpu"
        }
        'stop' {
            docker compose -f $ComposeFile down
            Write-Host "Stopped Unlimited-OCR sidecar."
        }
        'restart' {
            docker compose -f $ComposeFile down
            docker compose -f $ComposeFile up -d
            Wait-SidecarReady -TimeoutSec $WaitSeconds | Out-Null
        }
        'status' {
            docker compose -f $ComposeFile ps
            if (Test-SidecarHealth) {
                Write-Host "[OK] Health check passed: $HealthUrl"
            } else {
                Write-Host "[WARN] Sidecar not reachable at $HealthUrl"
            }
        }
    }
} finally {
    Pop-Location
}
