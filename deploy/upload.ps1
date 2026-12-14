# =============================================================
# Growth Tracker - 本地一键构建 + 上传 + 远程部署脚本（Windows）
# 流程：构建后端 jar -> 构建前端 dist -> 打包 -> scp 上传 ->
#       首次部署自动执行服务器初始化 -> 执行远程部署
# 用法：
#   .\deploy\upload.ps1 -Server 47.xx.xx.xx
#   .\deploy\upload.ps1 -Server 47.xx.xx.xx -User root -Port 22
#   .\deploy\upload.ps1 -Server 47.xx.xx.xx -KeyFile C:\Users\you\.ssh\id_rsa
#   .\deploy\upload.ps1 -Server 47.xx.xx.xx -SkipBuild   # 跳过构建，复用上次产物
# 提示：首次使用建议先配置 SSH 公钥免密登录，避免交互输入密码
# =============================================================
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [string]$Server,

    [string]$User = 'root',
    [int]$Port = 22,
    [string]$KeyFile = '',
    [switch]$SkipBuild
)

# 控制台切换为 UTF-8，避免 PowerShell 5.1 下中文输出乱码
try {
    & chcp 65001 | Out-Null
    [Console]::OutputEncoding = [System.Text.Encoding]::UTF8
}
catch { }

$ErrorActionPreference = 'Stop'

$ProjectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path   # deploy 目录
$ProjectRoot = Split-Path -Parent $ProjectRoot                    # 项目根目录
$BackendDir  = Join-Path $ProjectRoot 'backend'
$FrontendDir = Join-Path $ProjectRoot 'frontend'
$DeployDir   = Join-Path $ProjectRoot 'deploy'
$BuildDir    = Join-Path $DeployDir '.build'
$ReleasePkg  = Join-Path $BuildDir 'growth-release.tar.gz'
$ScriptsPkg  = Join-Path $BuildDir 'deploy-scripts.tar.gz'

# ---------------- 构建 ----------------
if (-not $SkipBuild) {
    Write-Host '==> 构建后端 JAR...' -ForegroundColor Cyan
    $JdkRoot = Join-Path $ProjectRoot '.tools\jdk17'
    $JdkHome = Get-ChildItem -LiteralPath $JdkRoot -Directory -ErrorAction SilentlyContinue |
        Where-Object { Test-Path -LiteralPath (Join-Path $_.FullName 'bin\java.exe') } |
        Select-Object -First 1
    if (-not $JdkHome) {
        throw 'JDK 17 was not found under .tools\jdk17.'
    }
    $MavenExe = Join-Path $ProjectRoot '.tools\maven\apache-maven-3.9.9\bin\mvn.cmd'
    if (-not (Test-Path -LiteralPath $MavenExe)) {
        $FoundMvn = Get-Command mvn.cmd -ErrorAction SilentlyContinue
        if ($FoundMvn) {
            $MavenExe = $FoundMvn.Source
        }
        else {
            throw 'Maven not found. 请将 Maven 放到 .tools\maven 或加入 PATH.'
        }
    }
    $env:JAVA_HOME = $JdkHome.FullName
    $env:Path = "$($JdkHome.FullName)\bin;$(Split-Path -Parent $MavenExe);$env:Path"
    & $MavenExe -B -DskipTests -f (Join-Path $BackendDir 'pom.xml') package
    if ($LASTEXITCODE -ne 0) { throw 'Backend build failed.' }

    Write-Host '==> 构建前端 dist...' -ForegroundColor Cyan
    $NpmExe = (Get-Command npm.cmd -ErrorAction Stop).Source
    Push-Location $FrontendDir
    try {
        & $NpmExe run build
        if ($LASTEXITCODE -ne 0) { throw 'Frontend build failed.' }
    }
    finally {
        Pop-Location
    }

    Write-Host '==> 组装发布目录...' -ForegroundColor Cyan
    $DistDir = Join-Path $BuildDir 'dist'
    New-Item -ItemType Directory -Force -Path (Join-Path $DistDir 'web') | Out-Null
    Copy-Item (Join-Path $BackendDir 'target\growth-tracker-1.0.0.jar') (Join-Path $DistDir 'app.jar') -Force
    Copy-Item (Join-Path $FrontendDir 'dist\*') (Join-Path $DistDir 'web') -Recurse -Force
}
else {
    Write-Host '==> 跳过构建（-SkipBuild），复用上次产物...' -ForegroundColor Yellow
}

# ---------------- 打包 ----------------
if (-not (Test-Path -LiteralPath (Join-Path $BuildDir 'dist\app.jar'))) {
    throw "发布产物不存在: $(Join-Path $BuildDir 'dist\app.jar')，请先不带 -SkipBuild 运行一次."
}
$TarExe = Get-Command tar.exe -ErrorAction SilentlyContinue
if (-not $TarExe) { throw '未找到 tar.exe（Windows 10 1803+ 自带），无法打包上传.' }

Write-Host '==> 打包发布产物...' -ForegroundColor Cyan
Push-Location (Join-Path $BuildDir 'dist')
try {
    & tar.exe -czf $ReleasePkg app.jar web
    if ($LASTEXITCODE -ne 0) { throw 'Release packaging failed.' }
}
finally {
    Pop-Location
}
Push-Location $DeployDir
try {
    & tar.exe -czf $ScriptsPkg aliyun
    if ($LASTEXITCODE -ne 0) { throw 'Scripts packaging failed.' }
}
finally {
    Pop-Location
}

# ---------------- 上传 ----------------
if (-not (Get-Command scp.exe -ErrorAction SilentlyContinue)) { throw '未找到 scp.exe，请安装 Windows OpenSSH 客户端.' }
if (-not (Get-Command ssh.exe -ErrorAction SilentlyContinue)) { throw '未找到 ssh.exe，请安装 Windows OpenSSH 客户端.' }

# scp 的端口参数是大写 -P（小写 -p 表示保留文件属性），ssh 是小写 -p
$scpArgs = @('-P', $Port)
if ($KeyFile) { $scpArgs += @('-i', $KeyFile) }
$sshArgs = @('-p', $Port)
if ($KeyFile) { $sshArgs += @('-i', $KeyFile) }
$target = "${User}@${Server}"

Write-Host "==> 上传发布包到 ${target}..." -ForegroundColor Cyan
& scp.exe @scpArgs $ReleasePkg "${target}:/tmp/growth-release.tar.gz"
if ($LASTEXITCODE -ne 0) { throw 'Release upload failed.' }
& scp.exe @scpArgs $ScriptsPkg "${target}:/tmp/growth-deploy-scripts.tar.gz"
if ($LASTEXITCODE -ne 0) { throw 'Scripts upload failed.' }

# ---------------- 远程部署 ----------------
$remoteCmd = @'
set -e
mkdir -p /tmp/growth-deploy-scripts /opt/growth-tracker/deploy-scripts
tar -xzf /tmp/growth-deploy-scripts.tar.gz -C /tmp/growth-deploy-scripts
cp -f /tmp/growth-deploy-scripts/aliyun/* /opt/growth-tracker/deploy-scripts/
# 清理 Windows 换行符，避免 CRLF 导致脚本无法执行
sed -i 's/\r$//' /opt/growth-tracker/deploy-scripts/*
if [ ! -f /etc/systemd/system/growth-tracker.service ]; then
  echo "==> 首次部署：执行服务器初始化 (install-env.sh)"
  bash /opt/growth-tracker/deploy-scripts/install-env.sh
fi
bash /opt/growth-tracker/deploy-scripts/deploy.sh /tmp/growth-release.tar.gz
'@

# here-string 保留 .ps1 文件的 CRLF 行尾，统一为 LF 后再传给远程 bash，
# 否则每行末尾的 \r 会导致远程命令解析失败（invalid option / 路径带 \r 等错误）
$remoteCmd = $remoteCmd -replace "`r`n", "`n"

Write-Host '==> 在服务器上执行部署...' -ForegroundColor Cyan
& ssh.exe @sshArgs $target $remoteCmd
if ($LASTEXITCODE -ne 0) { throw 'Remote deployment failed. 请查看上方服务器输出.' }

Write-Host ''
Write-Host "==> 部署完成，访问: http://$Server/" -ForegroundColor Green
Write-Host '    如无法访问，请检查阿里云安全组是否放行 80 端口.'
