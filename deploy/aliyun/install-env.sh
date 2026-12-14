#!/usr/bin/env bash
# =============================================================
# Growth Tracker - 阿里云 ECS 一键初始化脚本（首次部署执行一次）
# 功能：安装 JDK 17 + Nginx，创建运行用户与目录，
#       注册 systemd 服务与 Nginx 站点配置
# 用法：以 root 执行  bash install-env.sh
# =============================================================
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
APP_BASE="/opt/growth-tracker"
SERVICE_USER="growth"

if [ "$(id -u)" -ne 0 ]; then
  echo "[ERROR] 请使用 root 用户执行本脚本" >&2
  exit 1
fi

echo "==> [1/6] 检测系统与包管理器"
if command -v apt-get >/dev/null 2>&1; then
  PKG="apt"
elif command -v dnf >/dev/null 2>&1; then
  PKG="dnf"
elif command -v yum >/dev/null 2>&1; then
  PKG="yum"
else
  echo "[ERROR] 未检测到 apt/dnf/yum 包管理器" >&2
  exit 1
fi
echo "    包管理器: $PKG"

echo "==> [2/6] 安装 JDK 17"
install_jdk() {
  case "$PKG" in
    apt) apt-get update -y && apt-get install -y openjdk-17-jdk-headless ;;
    dnf) dnf install -y java-17-openjdk-devel ;;
    yum) yum install -y java-17-openjdk-devel ;;
  esac
}
if ! install_jdk; then
  echo "    包管理器安装失败，从清华 TUNA 镜像下载 Temurin 17"
  command -v curl >/dev/null 2>&1 || {
    case "$PKG" in
      apt) apt-get install -y curl ;;
      dnf) dnf install -y curl ;;
      yum) yum install -y curl ;;
    esac
  }
  # 版本如需更新，替换为 TUNA Adoptium 镜像上的新文件名
  TEMURIN_URL="https://mirrors.tuna.tsinghua.edu.cn/Adoptium/17/jdk/x64/linux/OpenJDK17U-jdk_x64_linux_hotspot_17.0.13_11.tar.gz"
  curl -fsSL "$TEMURIN_URL" -o /tmp/temurin17.tar.gz
  mkdir -p /usr/local/java17
  tar -xzf /tmp/temurin17.tar.gz -C /usr/local/java17 --strip-components=1
  rm -f /tmp/temurin17.tar.gz
fi
# 无论何种方式安装，统一软链供 systemd 服务引用
JAVA_BIN="$(readlink -f "$(command -v java)")"
JAVA_HOME_DIR="$(dirname "$(dirname "$JAVA_BIN")")"
ln -sfn "$JAVA_HOME_DIR" /usr/local/java17
echo "    $(/usr/local/java17/bin/java -version 2>&1 | head -n 1)"

echo "==> [3/6] 安装 Nginx"
case "$PKG" in
  apt) apt-get install -y nginx ;;
  dnf) dnf install -y nginx ;;
  yum)
    if ! yum install -y nginx; then
      yum install -y epel-release
      yum install -y nginx
    fi
    ;;
esac

echo "==> [4/6] 创建运行用户与目录结构"
if ! id -u "$SERVICE_USER" >/dev/null 2>&1; then
  useradd --system --home "$APP_BASE" --shell /usr/sbin/nologin "$SERVICE_USER"
fi
mkdir -p "$APP_BASE"/{releases,data,logs,backups,deploy-scripts}
# 占位版本：让 Nginx 在首次部署前即可正常启动
mkdir -p "$APP_BASE/placeholder/web"
echo '<h1>Growth Tracker</h1><p>服务尚未部署</p>' > "$APP_BASE/placeholder/web/index.html"
ln -sfn "$APP_BASE/placeholder" "$APP_BASE/current"
chown -R "$SERVICE_USER:$SERVICE_USER" "$APP_BASE"

echo "==> [5/6] 注册 systemd 服务与 Nginx 站点"
cp -f "$SCRIPT_DIR/growth-tracker.service" /etc/systemd/system/growth-tracker.service
systemctl daemon-reload
systemctl enable growth-tracker >/dev/null 2>&1 || true

cp -f "$SCRIPT_DIR/nginx.conf" /etc/nginx/conf.d/growth-tracker.conf
# 移除发行版默认站点，避免 80 端口冲突
rm -f /etc/nginx/sites-enabled/default /etc/nginx/conf.d/default.conf
nginx -t
systemctl enable nginx >/dev/null 2>&1 || true
systemctl restart nginx

echo "==> [6/6] 放行系统防火墙"
if command -v firewall-cmd >/dev/null 2>&1 && systemctl is-active --quiet firewalld 2>/dev/null; then
  firewall-cmd --permanent --add-service=http >/dev/null
  firewall-cmd --reload >/dev/null
  echo "    firewalld: 已放行 80/tcp"
fi
if command -v ufw >/dev/null 2>&1 && ufw status 2>/dev/null | grep -q '^Status: active'; then
  ufw allow 80/tcp >/dev/null
  echo "    ufw: 已放行 80/tcp"
fi

echo ""
echo "==> 初始化完成"
echo "    应用目录:   $APP_BASE"
echo "    后端服务:   growth-tracker (systemd)"
echo "    站点配置:   /etc/nginx/conf.d/growth-tracker.conf"
echo "    下一步:     在本地执行 deploy\\upload.ps1 上传并部署，"
echo "                或直接执行 bash $APP_BASE/deploy-scripts/deploy.sh <release.tar.gz>"
echo "    注意:       请到阿里云控制台【安全组】放行 80 (HTTP) 端口"
