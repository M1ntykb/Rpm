<#
.SYNOPSIS
  Re-encrypt existing objects under rpm/ and rpm-archive/ with SSE-S3.
  Uses a temp bucket rewrite because bucket default encryption does not rewrite existing objects.
#>
param(
  [string]$Endpoint = "http://127.0.0.1:9000",
  [string]$AccessKey = "M1nt031019",
  [string]$SecretKey = "M1nt031019",
  [string]$Bucket = "rpm",
  [string]$Alias = "rpmsse",
  [string[]]$Prefixes = @("rpm", "rpm-archive"),
  [string]$TempBucket = "rpm-sse-tmp"
)

$ErrorActionPreference = "Stop"

$epHost = $Endpoint
if ($Endpoint -match '127\.0\.0\.1|localhost') {
  $epHost = $Endpoint -replace '127\.0\.0\.1', 'host.docker.internal' -replace 'localhost', 'host.docker.internal'
}

$script = @"
#!/bin/sh
set -e
mc alias set $Alias $epHost $AccessKey $SecretKey --api S3v4
mc encrypt info $Alias/$Bucket
mc mb -p $Alias/$TempBucket 2>/dev/null || true
"@

foreach ($p in $Prefixes) {
  $script += @"

echo "=== reencrypt prefix $p ==="
mc rm --recursive --force --dangerous $Alias/$TempBucket/ 2>/dev/null || true
mc mv --recursive --enc-s3 $Alias/$Bucket/$p $Alias/$Bucket/$p/ $Alias/$TempBucket/$p/
mc mv --recursive --enc-s3 $Alias/$Bucket/$p $Alias/$TempBucket/$p/ $Alias/$Bucket/$p/
FIRST=`$(mc find $Alias/$Bucket/$p | head -1)
echo "FIRST=`$FIRST"
if [ -n "`$FIRST" ]; then mc stat "`$FIRST"; fi
"@
}

$script += @"

mc rb --force $Alias/$TempBucket 2>/dev/null || true
echo DONE
"@

$tmp = Join-Path $env:TEMP ("rpm-minio-reencrypt-" + [guid]::NewGuid().ToString("N") + ".sh")
[IO.File]::WriteAllText($tmp, ($script -replace "`r`n", "`n"))
Write-Host "Running via $tmp against $epHost"
docker run --rm --add-host=host.docker.internal:host-gateway -v "${tmp}:/tmp/reencrypt.sh:ro" --entrypoint sh minio/mc /tmp/reencrypt.sh
Remove-Item $tmp -Force -ErrorAction SilentlyContinue
Write-Host "Done."
