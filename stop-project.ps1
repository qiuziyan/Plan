[CmdletBinding()]
param(
    [switch]$Quiet
)

$ErrorActionPreference = 'Stop'

$ProjectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$RuntimeDir = Join-Path $ProjectRoot '.runtime'
$PidFile = Join-Path $RuntimeDir 'project-pids.json'
$EscapedRoot = [regex]::Escape($ProjectRoot)
$TargetIds = New-Object 'System.Collections.Generic.HashSet[int]'

function Add-TargetProcess {
    param([int]$ProcessId)

    if ($ProcessId -gt 0) {
        [void]$TargetIds.Add($ProcessId)
    }
}

if (Test-Path -LiteralPath $PidFile) {
    try {
        $state = Get-Content -Raw -LiteralPath $PidFile | ConvertFrom-Json
        Add-TargetProcess -ProcessId ([int]$state.backendPid)
        Add-TargetProcess -ProcessId ([int]$state.frontendPid)
    }
    catch {
        if (-not $Quiet) {
            Write-Warning 'Could not read the saved PID file; falling back to process detection.'
        }
    }
}

$processes = @(Get-CimInstance Win32_Process)
foreach ($process in $processes) {
    $commandLine = [string]$process.CommandLine
    $isProjectJava = $process.Name -eq 'java.exe' -and (
        $commandLine -match 'com\.example\.growth\.GrowthApplication' -or
        $commandLine -match 'growth-tracker.*\.jar' -or
        ($commandLine -match 'spring-boot:run' -and $commandLine -match $EscapedRoot)
    )
    $isProjectFrontend = $process.Name -eq 'node.exe' -and (
        $commandLine -match $EscapedRoot -and $commandLine -match 'vite'
    )
    $isProjectHelper = (
        $process.Name -in @('cmd.exe', 'esbuild.exe') -and
        $commandLine -match $EscapedRoot -and
        ($commandLine -match 'spring-boot:run' -or $commandLine -match 'vite' -or $commandLine -match 'esbuild')
    )
    if ($isProjectJava -or $isProjectFrontend -or $isProjectHelper) {
        Add-TargetProcess -ProcessId ([int]$process.ProcessId)
    }
}

foreach ($targetId in @($TargetIds)) {
    $process = $processes | Where-Object ProcessId -eq $targetId | Select-Object -First 1
    if ($process) {
        $commandLine = [string]$process.CommandLine
        $safeToStop = (
            $commandLine -match 'com\.example\.growth\.GrowthApplication' -or
            $commandLine -match 'growth-tracker.*\.jar' -or
            ($commandLine -match $EscapedRoot -and $commandLine -match 'spring-boot:run') -or
            ($commandLine -match $EscapedRoot -and $commandLine -match 'vite') -or
            ($commandLine -match $EscapedRoot -and $commandLine -match 'esbuild')
        )
        if (-not $safeToStop) {
            [void]$TargetIds.Remove($targetId)
        }
    }
    else {
        [void]$TargetIds.Remove($targetId)
    }
}

$stopped = @()
foreach ($targetId in $TargetIds) {
    $process = Get-Process -Id $targetId -ErrorAction SilentlyContinue
    if ($process) {
        if (-not $Quiet) {
            Write-Host "Stopping $($process.ProcessName) (PID $targetId)..."
        }
        Stop-Process -Id $targetId -Force -ErrorAction SilentlyContinue
        $stopped += $targetId
    }
}

Start-Sleep -Seconds 2

foreach ($port in @(8080, 5173)) {
    $client = New-Object System.Net.Sockets.TcpClient
    try {
        $task = $client.ConnectAsync('127.0.0.1', $port)
        if ($task.Wait(300) -and $client.Connected) {
            throw "Port $port is still in use."
        }
    }
    catch {
        if ($_.Exception.Message -like "Port $port is still in use.") {
            throw
        }
    }
    finally {
        $client.Close()
    }
}

if (Test-Path -LiteralPath $PidFile) {
    Remove-Item -LiteralPath $PidFile -Force
}

if (-not $Quiet) {
    if ($stopped.Count -eq 0) {
        Write-Host 'No running project services were found.'
    }
    else {
        Write-Host "Project services stopped: $($stopped -join ', ')"
    }
}
