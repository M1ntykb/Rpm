<#
.SYNOPSIS
  安装/准备 Tesseract OCR 语言包（tessdata），供 RPM 申报表扫描 PDF 识别。

.DESCRIPTION
  1. 可选 winget 安装 Tesseract-OCR（需网络）
  2. 下载 eng + chi_sim 到 script/tessdata（Tess4j 可直接使用，无需系统 PATH）
  3. 输出 dev 配置提示

.EXAMPLE
  .\script\shell\rpm_install_tesseract.ps1

.EXAMPLE
  .\script\shell\rpm_install_tesseract.ps1 -SkipWinget
#>
param(
    [switch] $SkipWinget,
    [string] $TessdataDir = ''
)

$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

$repoRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
if (-not $TessdataDir) {
    $TessdataDir = Join-Path $repoRoot 'script\tessdata'
}

function Write-Step($m) { Write-Host "[tesseract] $m" -ForegroundColor Cyan }

function Ensure-Dir($path) {
    if (-not (Test-Path $path)) {
        New-Item -ItemType Directory -Path $path -Force | Out-Null
    }
}

function Download-TessFile($name) {
    $dest = Join-Path $TessdataDir $name
    if (Test-Path $dest) {
        $size = (Get-Item $dest).Length
        if ($size -gt 1MB) {
            Write-Step "skip $name (exists $([math]::Round($size/1MB,1)) MB)"
            return $true
        }
    }
    $mirrors = @(
        "https://github.com/tesseract-ocr/tessdata/raw/main/$name",
        "https://ghproxy.net/https://github.com/tesseract-ocr/tessdata/raw/main/$name",
        "https://mirror.ghproxy.com/https://github.com/tesseract-ocr/tessdata/raw/main/$name"
    )
    $ok = $false
    foreach ($url in $mirrors) {
        try {
            Write-Step "download $name from $url ..."
            Invoke-WebRequest -Uri $url -OutFile $dest -UseBasicParsing -TimeoutSec 600
            if ((Get-Item $dest).Length -gt 1MB) {
                Write-Host "  ok -> $dest" -ForegroundColor Green
                $ok = $true
                break
            }
        } catch {
            Write-Host "  failed: $($_.Exception.Message)" -ForegroundColor DarkYellow
        }
    }
    if (-not $ok) {
        Write-Host "  ERROR: download $name failed; copy manually to $TessdataDir" -ForegroundColor Red
        return $false
    }
    return $true
}

Write-Step "tessdata dir: $TessdataDir"
Ensure-Dir $TessdataDir

if (-not $SkipWinget) {
    $tessExe = 'C:\Program Files\Tesseract-OCR\tesseract.exe'
    if (-not (Test-Path $tessExe)) {
        Write-Step 'try winget install UB-Mannheim.TesseractOCR (optional native CLI)'
        try {
            winget install --id UB-Mannheim.TesseractOCR -e --accept-package-agreements --accept-source-agreements 2>&1 | Out-Host
        } catch {
            Write-Host "  winget install skipped/failed: $($_.Exception.Message)" -ForegroundColor Yellow
        }
    } else {
        Write-Step "system tesseract already at $tessExe"
    }
}

Download-TessFile 'eng.traineddata' | Out-Null
$chiOk = Download-TessFile 'chi_sim.traineddata'

if (-not ((Test-Path (Join-Path $TessdataDir 'eng.traineddata')) -and (Test-Path (Join-Path $TessdataDir 'chi_sim.traineddata')))) {
    Write-Host @"

[tesseract] 语言包未齐全。请手动下载到:
  $TessdataDir
  - eng.traineddata
  - chi_sim.traineddata
来源: https://github.com/tesseract-ocr/tessdata/tree/main
"@ -ForegroundColor Yellow
    exit 2
}

Write-Host @"

[tesseract] Ready. Enable in application-dev.yml:

rpm:
  apply-form:
    ocr-enabled: true
    ocr-tesseract:
      enabled: true
      datapath: '$($TessdataDir -replace '\\','/')'
      language: chi_sim+eng

Then rebuild & restart ruoyi-admin (tess4j dependency).
"@ -ForegroundColor Green
