<#
.SYNOPSIS
  Enable MinIO bucket default SSE-S3 for the rpm bucket.
.PARAMETER Endpoint
  MinIO API endpoint, e.g. http://127.0.0.1:9000
.PARAMETER AccessKey / SecretKey
  Credentials (default matches local rpm stack)
.PARAMETER Bucket
  Bucket name (default rpm)
.PARAMETER Alias
  mc alias name (default rpmsse)
#>
param(
  [string]$Endpoint = "http://127.0.0.1:9000",
  [string]$AccessKey = "M1nt031019",
  [string]$SecretKey = "M1nt031019",
  [string]$Bucket = "rpm",
  [string]$Alias = "rpmsse"
)

$ErrorActionPreference = "Stop"

function Invoke-Mc([string[]]$McArgs) {
  $all = @("run", "--rm", "--network", "host", "--add-host=host.docker.internal:host-gateway",
    "--entrypoint", "mc", "minio/mc:latest") + $McArgs
  & docker @all
  if ($LASTEXITCODE -ne 0) {
    throw "mc failed: $($McArgs -join ' ') (exit=$LASTEXITCODE)"
  }
}

# Prefer host network on Linux; on Windows Docker Desktop, host.docker.internal is safer when Endpoint uses it.
$epHost = $Endpoint
if ($Endpoint -match '127\.0\.0\.1|localhost') {
  $epHost = $Endpoint -replace '127\.0\.0\.1', 'host.docker.internal' -replace 'localhost', 'host.docker.internal'
}

Write-Host "Alias $Alias -> $epHost bucket=$Bucket"
Invoke-Mc @("alias", "set", $Alias, $epHost, $AccessKey, $SecretKey, "--api", "S3v4")
Write-Host "Setting sse-s3 default encryption..."
Invoke-Mc @("encrypt", "set", "sse-s3", "${Alias}/${Bucket}")
Write-Host "encrypt info:"
Invoke-Mc @("encrypt", "info", "${Alias}/${Bucket}")
Write-Host "Done."
