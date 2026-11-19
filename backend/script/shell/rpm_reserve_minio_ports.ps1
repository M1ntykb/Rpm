<#
.SYNOPSIS
  把本机 MinIO 的 9000/9001 登记为 Windows 管理端口排除。

.DESCRIPTION
  WinNAT / 主机网络服务会占用一段动态 TCP 端口。这段没有星号，进程不能绑定。
  Docker 发布 9000 时就会报：
  bind: An attempt was made to access a socket in a way forbidden by its access permissions.

  带星号的管理排除（本机 8080、8800 已是这种）只是不让动态分配再抢走，服务仍然可以监听。
  本脚本把 9000-9001 登记成同样的管理排除。需要改系统时会弹出 UAC。
  端口已在监听，或已经登记并且可以绑定，则什么都不做。

.EXAMPLE
  powershell -ExecutionPolicy Bypass -File backend\script\shell\rpm_reserve_minio_ports.ps1
#>
param(
    [int] $StartPort = 9000,
    [int] $PortCount = 2,
    [string] $LogFile = $(Join-Path $env:TEMP 'rpm-reserve-minio-ports.log')
)

$ErrorActionPreference = 'Stop'

function Test-IsAdmin {
    $principal = New-Object Security.Principal.WindowsPrincipal([Security.Principal.WindowsIdentity]::GetCurrent())
    return $principal.IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)
}

function Get-BindState([int] $Port) {
    $listener = New-Object System.Net.Sockets.TcpListener([Net.IPAddress]::Any, $Port)
    try {
        $listener.Start()
        $listener.Stop()
        return 'Free'
    } catch {
        $inner = $_.Exception.InnerException
        if ($inner -is [System.Net.Sockets.SocketException]) {
            if ($inner.SocketErrorCode -eq 'AddressAlreadyInUse' -or $inner.ErrorCode -eq 10048) {
                return 'InUse'
            }
            if ($inner.SocketErrorCode -eq 'AccessDenied' -or $inner.ErrorCode -eq 10013) {
                return 'Forbidden'
            }
        }
        return 'Forbidden'
    }
}

function Test-AdministeredCover([string] $Family, [int] $Start, [int] $End) {
    $covered = @{}
    $text = & netsh interface $Family show excludedportrange protocol=tcp | Out-String
    foreach ($line in ($text -split "`r?`n")) {
        if ($line -notmatch '^\s*(\d+)\s+(\d+)\s+\*') {
            continue
        }
        $from = [int]$Matches[1]
        $to = [int]$Matches[2]
        for ($port = $from; $port -le $to; $port++) {
            $covered[$port] = $true
        }
    }
    for ($port = $Start; $port -le $End; $port++) {
        if (-not $covered.ContainsKey($port)) {
            return $false
        }
    }
    return $true
}

function Test-ReservationReady([int] $Start, [int] $End) {
    $ipv4 = Test-AdministeredCover 'ipv4' $Start $End
    $ipv6 = Test-AdministeredCover 'ipv6' $Start $End
    $blocked = $false
    for ($port = $Start; $port -le $End; $port++) {
        $state = Get-BindState $port
        Write-Host ("bind {0} {1}" -f $port, $state)
        if ($state -eq 'Forbidden') {
            $blocked = $true
        }
    }
    Write-Host ("administered ipv4={0} ipv6={1}" -f $ipv4, $ipv6)
    return ((-not $blocked) -and $ipv4 -and $ipv6)
}

if (-not (Test-IsAdmin)) {
    $endPort = $StartPort + $PortCount - 1
    if (Test-ReservationReady $StartPort $endPort) {
        Write-Host "OK: TCP $StartPort-$endPort already reserved and bindable" -ForegroundColor Green
        exit 0
    }
    $argList = @(
        '-NoProfile',
        '-ExecutionPolicy', 'Bypass',
        '-File', $PSCommandPath,
        '-StartPort', $StartPort,
        '-PortCount', $PortCount,
        '-LogFile', $LogFile
    )
    try {
        $proc = Start-Process -FilePath 'powershell.exe' -Verb RunAs -Wait -PassThru -ArgumentList $argList
    } catch {
        Write-Host "FAIL: 需要管理员批准 UAC 才能登记端口。$($_.Exception.Message)" -ForegroundColor Red
        exit 2
    }
    if ($null -eq $proc -or $null -eq $proc.ExitCode) {
        Write-Host 'FAIL: 未取得提权进程退出码。若弹出了 UAC，请选择是。' -ForegroundColor Red
        exit 2
    }
    exit $proc.ExitCode
}

function Add-AdministeredRange([string] $Family) {
    $output = & netsh interface $Family add excludedportrange protocol=tcp startport=$StartPort numberofports=$PortCount 2>&1 | Out-String
    $code = $LASTEXITCODE
    Write-Host ("netsh {0} add -> {1}" -f $Family, $code)
    Write-Host $output.Trim()
    return (Test-AdministeredCover $Family $StartPort ($StartPort + $PortCount - 1))
}

function Stop-NatService([string] $Name, [System.Collections.Generic.List[string]] $Stopped) {
    $svc = Get-Service -Name $Name -ErrorAction SilentlyContinue
    if ($null -eq $svc -or $svc.Status -ne 'Running') {
        Write-Host "$Name is not running"
        return
    }
    Write-Host "Stopping $Name"
    & net stop $Name
    if ($LASTEXITCODE -ne 0) {
        throw "net stop $Name failed with exit $LASTEXITCODE"
    }
    $Stopped.Add($Name)
}

function Start-StoppedServices([System.Collections.Generic.List[string]] $Stopped) {
    foreach ($name in $Stopped) {
        $svc = Get-Service -Name $name -ErrorAction SilentlyContinue
        if ($null -eq $svc -or $svc.Status -eq 'Running') {
            continue
        }
        Write-Host "Starting $name"
        & net start $name
        if ($LASTEXITCODE -ne 0) {
            Write-Host "WARN: net start $name failed with exit $LASTEXITCODE" -ForegroundColor Yellow
        }
    }
}

Start-Transcript -Path $LogFile -Force | Out-Null
$stopped = New-Object System.Collections.Generic.List[string]
$exitCode = 1
try {
    $endPort = $StartPort + $PortCount - 1
    Write-Host "Reserve TCP $StartPort-$endPort as administered exclusions"
    if (Test-ReservationReady $StartPort $endPort) {
        Write-Host "OK: $StartPort-$endPort already reserved and bindable" -ForegroundColor Green
        $exitCode = 0
    } else {
        $added4 = Add-AdministeredRange 'ipv4'
        $added6 = Add-AdministeredRange 'ipv6'
        if (-not ($added4 -and $added6)) {
            Stop-NatService 'winnat' $stopped
            $added4 = Add-AdministeredRange 'ipv4'
            $added6 = Add-AdministeredRange 'ipv6'
        }
        Start-StoppedServices $stopped
        Start-Sleep -Seconds 2
        if (-not (Test-ReservationReady $StartPort $endPort)) {
            Write-Host 'winnat 重启后端口仍不可绑定，继续停止 hns 后重试。'
            Stop-NatService 'hns' $stopped
            Add-AdministeredRange 'ipv4' | Out-Null
            Add-AdministeredRange 'ipv6' | Out-Null
            Start-StoppedServices $stopped
            Start-Sleep -Seconds 2
        }
        if (-not (Test-ReservationReady $StartPort $endPort)) {
            throw "登记后 $StartPort-$endPort 仍然不能绑定。"
        }
        Write-Host "OK: $StartPort-$endPort bindable" -ForegroundColor Green
        $exitCode = 0
    }
} catch {
    Write-Host "FAIL: $($_.Exception.Message)" -ForegroundColor Red
    $exitCode = 1
} finally {
    Start-StoppedServices $stopped
    try { Stop-Transcript | Out-Null } catch { }
}

exit $exitCode
