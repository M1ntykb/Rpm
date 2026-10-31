param(
    [string]$EvidenceDirectory,
    [string]$TestPattern = 'RpmContinuousHttpH2Test,RpmProjectCorrectionServiceImplTest,RpmProjectCorrectionWorkflowHandlerTest,RpmProjectStartupServiceTest,RpmProjectReportPrefillTest,RpmProjectPeriodRecordLineServiceTest,RpmApplyPreviewTest,RpmApplyValidationServiceImplValidationTest,RpmProjectServiceImplSubmitApplyIdempotentTest,RpmProjectServiceImplWritePathLockTest,FlwTaskServiceAuthTest,FlwInstanceServiceAuthTest,FlowInternalBypassFlagsTest,WarmFlowDataFillHandlerTest'
)

$ErrorActionPreference = 'Stop'
$repoRoot = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '../../..')).Path
if (-not $EvidenceDirectory) {
    $suffix = (Get-Date -Format 'yyyyMMdd-HHmmss') + '-' + [Guid]::NewGuid().ToString('N').Substring(0, 8)
    $EvidenceDirectory = Join-Path $repoRoot ".planning/rpm-continuous-h2-$suffix"
}
$evidencePath = [IO.Path]::GetFullPath($EvidenceDirectory)
if (Test-Path -LiteralPath $evidencePath) {
    throw "Evidence directory already exists; refusing to overwrite: $evidencePath"
}
New-Item -ItemType Directory -Path $evidencePath | Out-Null
$snapshot = Join-Path $evidencePath 'source'
New-Item -ItemType Directory -Path $snapshot | Out-Null

# Copy current build inputs to a fresh directory. Maven writes only inside this copy.
# Do not copy private keys, .env files, prior build outputs, or local upload fixtures.
Push-Location $repoRoot
try {
    $tracked = @(& git -c core.quotepath=false ls-files -- backend)
    if ($LASTEXITCODE -ne 0) { throw 'Unable to enumerate the current Git checkout' }
    $newTests = @(Get-ChildItem -LiteralPath (Join-Path $repoRoot 'backend/ruoyi-modules/ruoyi-rpm/src/test/java/org/dromara/rpm/acceptance') -Filter '*.java' -File |
        ForEach-Object { [IO.Path]::GetRelativePath($repoRoot, $_.FullName).Replace('\', '/') })
    $copied = @()
    foreach ($relative in @($tracked + $newTests | Sort-Object -Unique)) {
        # Only source/configuration inputs are needed; H2 fixtures are generated in memory.
        if ($relative -notmatch '^backend/(pom\.xml|[^/]+/.*pom\.xml|.*?/src/(main|test)/)') { continue }
        if ($relative -match '/src/test/resources/' -or $relative -match '/(target|keys)/' -or $relative -match '/\.env') { continue }
        $source = Join-Path $repoRoot $relative
        if (-not (Test-Path -LiteralPath $source -PathType Leaf)) { continue }
        $destination = Join-Path $snapshot $relative
        New-Item -ItemType Directory -Force -Path (Split-Path -Parent $destination) | Out-Null
        Copy-Item -LiteralPath $source -Destination $destination
        $copied += [PSCustomObject]@{ path = $relative; sha256 = (Get-FileHash -LiteralPath $source -Algorithm SHA256).Hash }
    }
    $copied | ConvertTo-Json -Depth 3 | Set-Content -LiteralPath (Join-Path $evidencePath 'source-manifest.json') -Encoding utf8
    & git status --short | Set-Content -LiteralPath (Join-Path $evidencePath 'git-status-before.txt') -Encoding utf8
} finally { Pop-Location }

$oldPath = $env:PATH
if ($env:JAVA_HOME) { $env:PATH = "$env:JAVA_HOME/bin;$oldPath" }
$mavenLog = Join-Path $evidencePath 'maven.log'
Push-Location (Join-Path $snapshot 'backend')
try {
    & mvn -B -ntp -pl ruoyi-modules/ruoyi-rpm -am test '-DskipTests=false' "-Dtest=$TestPattern" `
        '-Drpm.continuous.h2=true' "-Drpm.continuous.evidence=$evidencePath/http" `
        '-Dsurefire.failIfNoSpecifiedTests=false' '-DfailIfNoTests=false' *> $mavenLog
    $testExitCode = $LASTEXITCODE
    Get-Content -LiteralPath $mavenLog -Tail 60
    Write-Output "Evidence: $evidencePath"
    exit $testExitCode
} finally {
    Pop-Location
    $env:PATH = $oldPath
}
