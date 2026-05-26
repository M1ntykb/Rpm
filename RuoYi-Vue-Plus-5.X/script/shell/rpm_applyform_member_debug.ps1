<#
.SYNOPSIS
  导出 PDF 申报表 OCR 成员调试文件（ocr-member-region.txt 等），便于排查「只识别 4 人」问题。

.EXAMPLE
  # 1) 从 MinIO/本地下载申报 PDF 后执行（把路径换成你的文件）：
  Set-Location F:\Code\RuoYi-Vue-Plus-5.X\RuoYi-Vue-Plus-5.X
  .\script\shell\rpm_applyform_member_debug.ps1 -PdfPath "D:\Downloads\你的申报表.pdf"

  # 2) 输出目录默认为 PDF 同目录，会生成：
  #    ocr-member-region.txt  — 成员表区域高 DPI OCR 原文（最重要）
  #    ocr-member-block.txt   — 全页 OCR 中截取的成员段
  #    ocr-raw.txt              — 全页 OCR 原文
  #    ocr-member-parsed.txt    — 解析出的成员列表
#>
param(
    [Parameter(Mandatory = $true)]
    [string] $PdfPath,
    [string] $OutDir = ''
)

$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

$pdf = (Resolve-Path -LiteralPath $PdfPath).Path
if (-not (Test-Path -LiteralPath $pdf)) {
    throw "PDF not found: $PdfPath"
}
if (-not $OutDir) {
    $OutDir = Split-Path -Parent $pdf
}
$OutDir = (Resolve-Path -LiteralPath $OutDir).Path

$repoRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$moduleDir = Join-Path $repoRoot 'ruoyi-modules\ruoyi-rpm'

Write-Host "[member_debug] PDF: $pdf" -ForegroundColor Cyan
Write-Host "[member_debug] OUT: $OutDir" -ForegroundColor Cyan

Set-Location $moduleDir
mvn -q compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java `
    "-Dexec.mainClass=org.dromara.rpm.service.support.applyform.RpmApplyFormOcrMemberDebugCli" `
    "-Dexec.args=$pdf $OutDir"

Write-Host ""
Write-Host "请把以下文件发给我（或打开查看成员区 OCR 是否只有 4 行姓名）：" -ForegroundColor Yellow
Write-Host "  $(Join-Path $OutDir 'ocr-member-region.txt')"
Write-Host "  $(Join-Path $OutDir 'ocr-member-parsed.txt')"
