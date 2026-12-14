[CmdletBinding()]
param()

$ErrorActionPreference = 'Stop'

$ProjectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$Git = Join-Path $ProjectRoot '.tools\mingit\cmd\git.exe'
$RemoteName = 'origin'
$RemoteUrl = 'https://github.com/qiuziyan/Plan.git'

if (-not (Test-Path -LiteralPath $Git)) {
    throw "Git was not found at $Git"
}

$SafeArgs = @('-c', "safe.directory=$ProjectRoot")

if (-not (Test-Path -LiteralPath (Join-Path $ProjectRoot '.git'))) {
    & $Git @SafeArgs init
}

& $Git @SafeArgs config user.name 'qiuziyan'
& $Git @SafeArgs config user.email 'qiuziyan@users.noreply.github.com'
& $Git @SafeArgs branch -M main
& $Git @SafeArgs add .

$status = & $Git -c "safe.directory=$ProjectRoot" status --porcelain
if ($status) {
    & $Git @SafeArgs commit -m 'Initial commit'
}
else {
    Write-Host 'No changes to commit.'
}

$remotes = & $Git -c "safe.directory=$ProjectRoot" remote
if ($remotes -notcontains $RemoteName) {
    & $Git @SafeArgs remote add $RemoteName $RemoteUrl
}

$Token = Read-Host -Prompt 'Paste your GitHub token'
if (-not $Token) {
    throw 'A GitHub token is required.'
}

& $Git @SafeArgs -c "http.extraheader=AUTHORIZATION: Bearer $Token" push -u $RemoteName main

Write-Host ''
Write-Host 'Push completed.'
& $Git @SafeArgs remote -v
& $Git @SafeArgs log -1 --oneline
