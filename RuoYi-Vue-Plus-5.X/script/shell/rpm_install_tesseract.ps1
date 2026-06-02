# Tesseract OCR installation for RPM (Windows)
# Downloads Tesseract installer + language packs, sets PATH and TESSDATA_PREFIX

param(
    [string] $InstallDir = '',
    [string] $DataDir = '',
    [switch] $Force,
    [switch] $SkipInstaller,
    [switch] $LanguagePacksOnly
)

$ErrorActionPreference = 'Stop'

if (-not $InstallDir) {
    $InstallDir = (Join-Path $PSScriptRoot '..\..\tesseract-ocr')
}
if (-not $DataDir) {
    $DataDir = (Join-Path $PSScriptRoot '..\..\script\tessdata')
}
$InstallDir = [System.IO.Path]::GetFullPath($InstallDir)
$DataDir = [System.IO.Path]::GetFullPath($DataDir)

$INSTALLER_CANDIDATES = @(
    'https://github.com/UB-Mannheim/tesseract/releases/download/v5.5.0/tesseract-ocr-w64-setup-v5.5.0.20241111.exe',
    'https://digi.bib.uni-mannheim.de/tesseract/tesseract-ocr-w64-setup-5.5.0.20241111.exe'
)

$LANGUAGE_PACKS = @(
    @{ Lang = 'chi_sim'; Url = 'https://github.com/tesseract-ocr/tessdata/raw/main/chi_sim.traineddata'; MinMB = 10 },
    @{ Lang = 'eng'; Url = 'https://github.com/tesseract-ocr/tessdata/raw/main/eng.traineddata'; MinMB = 5 },
    @{ Lang = 'osd'; Url = 'https://github.com/tesseract-ocr/tessdata/raw/main/osd.traineddata'; MinMB = 0.1 }
)

function Write-Step($msg) {
    Write-Host "[Tesseract] $msg" -ForegroundColor Cyan
}

function Write-Info($msg) {
    Write-Host "  $msg" -ForegroundColor DarkGray
}

function Test-TesseractInstalled {
    $cmd = Get-Command tesseract -ErrorAction SilentlyContinue
    if ($cmd) { return $true }
    $candidates = @(
        (Join-Path $InstallDir 'tesseract.exe'),
        (Join-Path $InstallDir 'bin\tesseract.exe'),
        'C:\Program Files\Tesseract-OCR\tesseract.exe'
    )
    foreach ($p in $candidates) {
        if (Test-Path $p) { return $true }
    }
    return $false
}

function Get-TesseractExe {
    $cmd = Get-Command tesseract -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    foreach ($p in @(
        (Join-Path $InstallDir 'tesseract.exe'),
        (Join-Path $InstallDir 'bin\tesseract.exe'),
        'C:\Program Files\Tesseract-OCR\tesseract.exe'
    )) {
        if (Test-Path $p) { return $p }
    }
    return $null
}

function Download-File {
    param(
        [string] $Url,
        [string] $OutFile,
        [int] $TimeoutSec = 600
    )

    Write-Step "Downloading: $Url"
    Write-Info "Target: $OutFile"

    if (Get-Command curl.exe -ErrorAction SilentlyContinue) {
        & curl.exe -L --retry 3 --retry-delay 2 --connect-timeout 30 --max-time $TimeoutSec `
            -o $OutFile $Url
        if ($LASTEXITCODE -eq 0 -and (Test-Path $OutFile) -and (Get-Item $OutFile).Length -gt 0) {
            return
        }
        Write-Host "curl download failed, trying Invoke-WebRequest..." -ForegroundColor Yellow
    }

    Invoke-WebRequest -Uri $Url -OutFile $OutFile -UseBasicParsing -TimeoutSec $TimeoutSec
}

function Install-TesseractEngine {
    if ((Test-TesseractInstalled) -and -not $Force) {
        Write-Step 'Tesseract already installed (use -Force to reinstall)'
        return
    }

    # Prefer winget on Windows (more reliable than direct GitHub download in restricted networks)
    if (Get-Command winget -ErrorAction SilentlyContinue) {
        Write-Step 'Trying winget install UB-Mannheim.TesseractOCR...'
        try {
            $winget = Start-Process -FilePath 'winget' `
                -ArgumentList 'install','--id','UB-Mannheim.TesseractOCR','-e','--accept-package-agreements','--accept-source-agreements' `
                -Wait -PassThru -NoNewWindow
            if ($winget.ExitCode -eq 0 -and (Get-TesseractExe)) {
                Write-Step 'winget install succeeded'
                return
            }
            Write-Host "winget exit $($winget.ExitCode), falling back to installer download..." -ForegroundColor Yellow
        } catch {
            Write-Host "winget failed: $_" -ForegroundColor Yellow
        }
    }

    $installer = Join-Path $env:TEMP 'tesseract-setup-rpm.exe'

    if ((Test-Path $installer) -and -not $Force) {
        $sizeMB = [math]::Round((Get-Item $installer).Length / 1MB, 2)
        if ($sizeMB -lt 1) {
            Remove-Item $installer -Force
        } else {
            Write-Step "Using cached installer ($sizeMB MB): $installer"
        }
    }

    if (-not (Test-Path $installer) -or $Force) {
        $downloaded = $false
        foreach ($url in $INSTALLER_CANDIDATES) {
            try {
                Download-File -Url $url -OutFile $installer -TimeoutSec 900
                $sizeMB = [math]::Round((Get-Item $installer).Length / 1MB, 2)
                if ($sizeMB -lt 1) {
                    throw "Downloaded file too small ($sizeMB MB)"
                }
                Write-Step "Installer downloaded ($sizeMB MB)"
                $downloaded = $true
                break
            } catch {
                Write-Host "Mirror failed: $url" -ForegroundColor Yellow
                Write-Host "  Reason: $_" -ForegroundColor DarkGray
                if (Test-Path $installer) { Remove-Item $installer -Force -ErrorAction SilentlyContinue }
            }
        }
        if (-not $downloaded) {
            throw 'All installer mirrors failed. Download manually from UB-Mannheim releases.'
        }
    }

    if (-not (Test-Path $InstallDir)) {
        New-Item -ItemType Directory -Path $InstallDir -Force | Out-Null
    }

    Write-Step "Running silent install to: $InstallDir"
    $proc = Start-Process -FilePath $installer -ArgumentList "/S /D=`"$InstallDir`"" -Wait -PassThru
    if ($proc.ExitCode -ne 0) {
        throw "Installer exit code: $($proc.ExitCode)"
    }

    $binDirs = @(
        (Join-Path $InstallDir 'bin'),
        $InstallDir,
        'C:\Program Files\Tesseract-OCR'
    )
    foreach ($bin in $binDirs) {
        $exe = Join-Path $bin 'tesseract.exe'
        if (Test-Path $exe) {
            Write-Step "Found tesseract.exe: $exe"
            $machinePath = [Environment]::GetEnvironmentVariable('PATH', 'Machine')
            if ($machinePath -notlike "*$bin*") {
                Write-Step "Adding to Machine PATH: $bin"
                [Environment]::SetEnvironmentVariable('PATH', "$machinePath;$bin", 'Machine')
            }
            $env:PATH = "$env:PATH;$bin"
            return
        }
    }

    throw 'Install finished but tesseract.exe not found in expected locations'
}

function Install-LanguagePacks {
    Write-Step "Language packs directory: $DataDir"

    if (-not (Test-Path $DataDir)) {
        New-Item -ItemType Directory -Path $DataDir -Force | Out-Null
    }

    foreach ($pack in $LANGUAGE_PACKS) {
        $lang = $pack.Lang
        $url = $pack.Url
        $minMB = $pack.MinMB
        $target = Join-Path $DataDir "$lang.traineddata"

        if (Test-Path $target) {
            $sizeMB = [math]::Round((Get-Item $target).Length / 1MB, 2)
            if ($sizeMB -ge $minMB) {
                Write-Step "[$lang] Already present ($sizeMB MB)"
                continue
            }
            Write-Host "[$lang] Existing file too small, re-downloading..." -ForegroundColor Yellow
            Remove-Item $target -Force
        }

        try {
            Download-File -Url $url -OutFile $target -TimeoutSec 900
            $sizeMB = [math]::Round((Get-Item $target).Length / 1MB, 2)
            Write-Step "[$lang] Downloaded ($sizeMB MB)"
        } catch {
            Write-Host "[$lang] Download failed: $_" -ForegroundColor Red
            if (Test-Path $target) { Remove-Item $target -Force -ErrorAction SilentlyContinue }
        }
    }

    [Environment]::SetEnvironmentVariable('TESSDATA_PREFIX', $DataDir, 'Machine')
    $env:TESSDATA_PREFIX = $DataDir
    Write-Step "TESSDATA_PREFIX set to: $DataDir"
}

function Test-Configuration {
    $exe = Get-TesseractExe
    if (-not $exe) {
        Write-Host 'Tesseract executable not found after install' -ForegroundColor Red
        return $false
    }

    $ver = & $exe --version 2>&1 | Select-Object -First 1
    Write-Step "Version: $ver"

    $env:TESSDATA_PREFIX = $DataDir
    $langs = & $exe --list-langs 2>&1 | Where-Object { $_ -and $_ -notmatch 'List of available' }
    Write-Step ("Languages: " + ($langs -join ', '))

    $ok = ($langs -contains 'chi_sim') -and ($langs -contains 'eng')
    if ($ok) {
        Write-Step 'chi_sim + eng ready'
    } else {
        Write-Host 'Warning: chi_sim or eng not listed' -ForegroundColor Yellow
    }
    return $ok
}

try {
    Write-Step '=== Tesseract OCR Installation ==='
    Write-Host "InstallDir: $InstallDir" -ForegroundColor Gray
    Write-Host "DataDir:    $DataDir" -ForegroundColor Gray

    if (-not $LanguagePacksOnly) {
        if ($SkipInstaller) {
            Write-Step 'SkipInstaller: skipping engine install'
        } elseif ((Test-TesseractInstalled) -and -not $Force) {
            Write-Step 'Tesseract already installed (use -Force to reinstall)'
            $exe = Get-TesseractExe
            if ($exe) {
                $ver = & $exe --version 2>&1 | Select-Object -First 1
                Write-Host $ver -ForegroundColor Green
            }
        } else {
            Install-TesseractEngine
        }
    }

    Install-LanguagePacks

    $ready = Test-Configuration

    Write-Step '=== Installation Complete ==='
    Write-Host @"

Summary:
  Tesseract exe: $(if (Get-TesseractExe) { Get-TesseractExe } else { 'NOT FOUND' })
  TESSDATA_PREFIX: $DataDir
  Ready for OCR: $(if ($ready) { 'YES' } else { 'PARTIAL - check warnings above' })

Next:
  1. Restart IDE and ruoyi-admin.jar
  2. .\script\shell\rpm_ocr_health_check.ps1 -CheckTesseractInstall
  3. .\script\shell\rpm_applyform_parse_smoke.ps1 -IncludePdfParse -PdfOssId <id> -Strict

"@ -ForegroundColor Green

    if (-not (Get-TesseractExe)) { exit 1 }
    exit 0
} catch {
    Write-Host "ERROR: $_" -ForegroundColor Red
    Write-Host $_.ScriptStackTrace -ForegroundColor DarkGray
    exit 1
}
