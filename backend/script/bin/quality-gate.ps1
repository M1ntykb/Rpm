param(
    [string[]]$FrontendFiles = @(),
    [string]$BackendModules = "ruoyi-admin,ruoyi-modules/ruoyi-rpm",
    [switch]$SkipBackend,
    [string]$ReportFile = ""
)

$ErrorActionPreference = "Stop"

function Invoke-Step {
    param(
        [string]$Title,
        [scriptblock]$Action
    )
    Write-Host ""
    Write-Host "==> $Title" -ForegroundColor Cyan
    & $Action
}

function Invoke-Cli {
    param(
        [scriptblock]$Action,
        [string]$FailMessage
    )
    & $Action
    if ($LASTEXITCODE -ne 0) {
        throw $FailMessage
    }
}

function New-Result {
    param(
        [string]$Name,
        [bool]$Passed,
        [double]$DurationMs,
        [string]$Message
    )
    return [PSCustomObject]@{
        step       = $Name
        passed     = $Passed
        durationMs = [math]::Round($DurationMs, 2)
        message    = $Message
    }
}

function Resolve-ReportPath {
    param(
        [string]$PathValue,
        [string]$RepoRoot
    )
    if ([string]::IsNullOrWhiteSpace($PathValue)) {
        $stamp = Get-Date -Format "yyyyMMdd_HHmmss"
        return (Join-Path $RepoRoot "logs\quality-gate-$stamp.json")
    }
    if ([System.IO.Path]::IsPathRooted($PathValue)) {
        return $PathValue
    }
    return (Join-Path $RepoRoot $PathValue)
}

function Normalize-FrontendFiles {
    param([string[]]$Items)
    $result = @()
    foreach ($item in $Items) {
        if ([string]::IsNullOrWhiteSpace($item)) {
            continue
        }
        $parts = $item -split ","
        foreach ($p in $parts) {
            $trimmed = $p.Trim()
            if (-not [string]::IsNullOrWhiteSpace($trimmed)) {
                $result += $trimmed
            }
        }
    }
    return $result
}

$repoRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$frontendRoot = Join-Path $repoRoot "..\plus-ui-ts"
$frontendRoot = (Resolve-Path $frontendRoot).Path
$normalizedFrontendFiles = Normalize-FrontendFiles -Items $FrontendFiles
$results = @()
$reportPath = Resolve-ReportPath -PathValue $ReportFile -RepoRoot $repoRoot
$startedAt = Get-Date

try {
    if (-not $SkipBackend) {
        $sw = [System.Diagnostics.Stopwatch]::StartNew()
        Invoke-Step "Backend compile check ($BackendModules)" {
            Set-Location $repoRoot
            Invoke-Cli -FailMessage "Backend compile failed." -Action {
                mvn -pl $BackendModules -am -DskipTests compile -q
            }
        }
        $sw.Stop()
        $results += New-Result -Name "backend_compile" -Passed $true -DurationMs $sw.Elapsed.TotalMilliseconds -Message "ok"
    }

    if ($normalizedFrontendFiles.Count -gt 0) {
        $swFmt = [System.Diagnostics.Stopwatch]::StartNew()
        Invoke-Step "Frontend prettier format (changed files only)" {
            Set-Location $frontendRoot
            Invoke-Cli -FailMessage "Frontend prettier failed." -Action {
                npx prettier --write @normalizedFrontendFiles
            }
        }
        $swFmt.Stop()
        $results += New-Result -Name "frontend_prettier" -Passed $true -DurationMs $swFmt.Elapsed.TotalMilliseconds -Message ("files=" + ($normalizedFrontendFiles -join ","))

        $swLint = [System.Diagnostics.Stopwatch]::StartNew()
        Invoke-Step "Frontend eslint check (changed files only)" {
            Set-Location $frontendRoot
            Invoke-Cli -FailMessage "Frontend eslint failed." -Action {
                npx eslint @normalizedFrontendFiles
            }
        }
        $swLint.Stop()
        $results += New-Result -Name "frontend_eslint" -Passed $true -DurationMs $swLint.Elapsed.TotalMilliseconds -Message ("files=" + ($normalizedFrontendFiles -join ","))
    }

    Write-Host ""
    Write-Host "Quality gate passed." -ForegroundColor Green
}
catch {
    $results += New-Result -Name "failed_step" -Passed $false -DurationMs 0 -Message $_.Exception.Message
    Write-Error $_.Exception.Message
    throw
}
finally {
    $endedAt = Get-Date
    $reportDir = Split-Path -Parent $reportPath
    if (-not (Test-Path $reportDir)) {
        New-Item -Path $reportDir -ItemType Directory -Force | Out-Null
    }
    $summary = [PSCustomObject]@{
        startedAt      = $startedAt.ToString("o")
        endedAt        = $endedAt.ToString("o")
        durationMs     = [math]::Round(($endedAt - $startedAt).TotalMilliseconds, 2)
        repositoryRoot = $repoRoot
        backendModules = $BackendModules
        frontendFiles  = $normalizedFrontendFiles
        skipBackend    = [bool]$SkipBackend
        steps          = $results
    }
    $summary | ConvertTo-Json -Depth 6 | Set-Content -Path $reportPath -Encoding UTF8
    Write-Host ("Report: " + $reportPath) -ForegroundColor Yellow
}

