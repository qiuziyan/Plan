[CmdletBinding()]
param(
    [switch]$Rebuild
)

$ErrorActionPreference = 'Stop'

$ProjectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$BackendDir = Join-Path $ProjectRoot 'backend'
$FrontendDir = Join-Path $ProjectRoot 'frontend'
$RuntimeDir = Join-Path $ProjectRoot '.runtime'
$LogDir = Join-Path $RuntimeDir 'logs'
$PidFile = Join-Path $RuntimeDir 'project-pids.json'
$StopScript = Join-Path $ProjectRoot 'stop-project.ps1'
$JarFile = Join-Path $BackendDir 'target\growth-tracker-1.0.0.jar'
$ViteScript = Join-Path $FrontendDir 'node_modules\vite\bin\vite.js'

New-Item -ItemType Directory -Force -Path $RuntimeDir | Out-Null
New-Item -ItemType Directory -Force -Path $LogDir | Out-Null

function Test-PortInUse {
    param([int]$Port)

    $client = New-Object System.Net.Sockets.TcpClient
    try {
        $task = $client.ConnectAsync('127.0.0.1', $Port)
        return $task.Wait(300) -and $client.Connected
    }
    catch {
        return $false
    }
    finally {
        $client.Close()
    }
}

function Wait-ForUrl {
    param(
        [string]$Url,
        [System.Diagnostics.Process]$Process,
        [int]$TimeoutSeconds = 40
    )

    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        if ($Process.HasExited) {
            return $false
        }
        try {
            $response = Invoke-WebRequest -Uri $Url -UseBasicParsing -TimeoutSec 2
            if ($response.StatusCode -ge 200 -and $response.StatusCode -lt 500) {
                return $true
            }
        }
        catch {
            Start-Sleep -Milliseconds 500
        }
    }
    return $false
}

if ((Test-PortInUse 8080) -or (Test-PortInUse 5173)) {
    throw 'Port 8080 or 5173 is already in use. Run .\stop-project.ps1 first.'
}

$JdkRoot = Join-Path $ProjectRoot '.tools\jdk17'
$JdkHome = Get-ChildItem -LiteralPath $JdkRoot -Directory -ErrorAction SilentlyContinue |
    Where-Object { Test-Path -LiteralPath (Join-Path $_.FullName 'bin\java.exe') } |
    Select-Object -First 1
if (-not $JdkHome) {
    throw 'JDK 17 was not found under .tools\jdk17.'
}
$JavaExe = Join-Path $JdkHome.FullName 'bin\java.exe'
$MavenExe = Join-Path $ProjectRoot '.tools\maven\apache-maven-3.9.9\bin\mvn.cmd'

if ($Rebuild -or -not (Test-Path -LiteralPath $JarFile)) {
    if (-not (Test-Path -LiteralPath $MavenExe)) {
        throw 'Maven was not found under .tools\maven.'
    }
    $env:JAVA_HOME = $JdkHome.FullName
    $env:Path = "$($JdkHome.FullName)\bin;$(Split-Path -Parent $MavenExe);$env:Path"
    Write-Host 'Building backend JAR...'
    & $MavenExe -B -DskipTests -f (Join-Path $BackendDir 'pom.xml') package
    if ($LASTEXITCODE -ne 0) {
        throw 'Backend build failed.'
    }
}

if (-not (Test-Path -LiteralPath $ViteScript)) {
    $NpmExe = (Get-Command npm.cmd -ErrorAction Stop).Source
    Write-Host 'Installing frontend dependencies...'
    Push-Location $FrontendDir
    try {
        & $NpmExe install
        if ($LASTEXITCODE -ne 0) {
            throw 'Frontend dependency installation failed.'
        }
    }
    finally {
        Pop-Location
    }
}

$NodeExe = (Get-Command node.exe -ErrorAction Stop).Source
$BackendOut = Join-Path $LogDir 'backend.out.log'
$BackendErr = Join-Path $LogDir 'backend.err.log'
$FrontendOut = Join-Path $LogDir 'frontend.out.log'
$FrontendErr = Join-Path $LogDir 'frontend.err.log'

$backendProcess = $null
$frontendProcess = $null

try {
    $backendProcess = Start-Process `
        -FilePath $JavaExe `
        -ArgumentList @('-jar', "`"$JarFile`"") `
        -WorkingDirectory $BackendDir `
        -WindowStyle Hidden `
        -RedirectStandardOutput $BackendOut `
        -RedirectStandardError $BackendErr `
        -PassThru

    $frontendProcess = Start-Process `
        -FilePath $NodeExe `
        -ArgumentList @("`"$ViteScript`"", '--host', '127.0.0.1', '--port', '5173') `
        -WorkingDirectory $FrontendDir `
        -WindowStyle Hidden `
        -RedirectStandardOutput $FrontendOut `
        -RedirectStandardError $FrontendErr `
        -PassThru

    @{
        backendPid = $backendProcess.Id
        frontendPid = $frontendProcess.Id
        startedAt = (Get-Date).ToString('yyyy-MM-dd HH:mm:ss')
    } | ConvertTo-Json | Set-Content -LiteralPath $PidFile -Encoding utf8

    $backendReady = Wait-ForUrl -Url 'http://127.0.0.1:8080/h2-console' -Process $backendProcess
    $frontendReady = Wait-ForUrl -Url 'http://127.0.0.1:5173/' -Process $frontendProcess

    if (-not $backendReady -or -not $frontendReady) {
        throw "Project did not become ready. Check logs in $LogDir."
    }

    Write-Host ''
    Write-Host 'Project started successfully.'
    Write-Host 'App:      http://127.0.0.1:5173/'
    Write-Host 'API:      http://127.0.0.1:8080/api'
    Write-Host 'H2:       http://127.0.0.1:8080/h2-console'
    Write-Host "Logs:     $LogDir"
    Write-Host 'Stop:     .\stop-project.ps1'
}
catch {
    if (Test-Path -LiteralPath $StopScript) {
        & $StopScript -Quiet
    }
    throw
}
