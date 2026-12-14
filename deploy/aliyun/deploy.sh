#!/usr/bin/env bash
# =============================================================
# Growth Tracker - 服务器端部署脚本
# 安装新的发布包（tar.gz），切换版本软链接，刷新配置并重启服务
# 发布包内容：app.jar 与 web/ 目录（前端构建产物）
# 用法：bash deploy.sh /tmp/growth-release.tar.gz
# =============================================================
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
APP_BASE="/opt/growth-tracker"
SERVICE_USER="growth"
KEEP_RELEASES=5

RELEASE_TAR="${1:-}"
if [ -z "$RELEASE_TAR" ] || [ ! -f "$RELEASE_TAR" ]; then
  echo "用法: $0 <release.tar.gz>" >&2
  echo "发布包需包含: app.jar 与 web/index.html" >&2
  exit 1
fi
if [ "$(id -u)" -ne 0 ]; then
  echo "[ERROR] 请使用 root 用户执行本脚本" >&2
  exit 1
fi

# 兜底：手动部署未执行 install-env.sh 时创建基础结构
id -u "$SERVICE_USER" >/dev/null 2>&1 ||
  useradd --system --home "$APP_BASE" --shell /usr/sbin/nologin "$SERVICE_USER"
mkdir -p "$APP_BASE"/{releases,data,logs,backups}

echo "==> [1/6] 校验发布包"
STAGING="$(mktemp -d /tmp/growth-release.XXXXXX)"
trap 'rm -rf "$STAGING"' EXIT
tar -xzf "$RELEASE_TAR" -C "$STAGING"
[ -f "$STAGING/app.jar" ] || { echo "[ERROR] 发布包缺少 app.jar" >&2; exit 1; }
[ -f "$STAGING/web/index.html" ] || { echo "[ERROR] 发布包缺少 web/index.html" >&2; exit 1; }

echo "==> [2/6] 安装到版本目录"
VERSION_DIR="$APP_BASE/releases/$(date +%Y%m%d-%H%M%S)"
mkdir -p "$VERSION_DIR"
mv "$STAGING/app.jar" "$VERSION_DIR/app.jar"
mv "$STAGING/web" "$VERSION_DIR/web"
chown -R "$SERVICE_USER:$SERVICE_USER" "$VERSION_DIR"
echo "    版本目录: $VERSION_DIR"

echo "==> [3/6] 切换 current 软链接"
ln -sfn "$VERSION_DIR" "$APP_BASE/current"
# 首次部署后移除占位目录
rm -rf "$APP_BASE/placeholder"

echo "==> [4/6] 刷新 systemd 服务与 Nginx 配置"
cp -f "$SCRIPT_DIR/growth-tracker.service" /etc/systemd/system/growth-tracker.service
systemctl daemon-reload
cp -f "$SCRIPT_DIR/nginx.conf" /etc/nginx/conf.d/growth-tracker.conf
nginx -t
if systemctl is-active --quiet nginx; then
  systemctl reload nginx
else
  systemctl start nginx
fi

echo "==> [5/6] 重启后端服务"
systemctl restart growth-tracker

echo "==> [6/6] 健康检查"
for i in $(seq 1 30); do
  CODE="$(curl -s -o /dev/null -w '%{http_code}' http://127.0.0.1:8080/api/auth/me || true)"
  if [ "$CODE" = "200" ] || [ "$CODE" = "401" ] || [ "$CODE" = "403" ]; then
    echo "    后端已就绪 (HTTP $CODE)"
    break
  fi
  if [ "$i" -eq 30 ]; then
    echo "[ERROR] 后端启动超时，请检查: journalctl -u growth-tracker -n 50" >&2
    exit 1
  fi
  sleep 1
done
CODE80="$(curl -s -o /dev/null -w '%{http_code}' http://127.0.0.1/ || true)"
if [ "$CODE80" != "200" ]; then
  echo "[WARN] 前端页面检查返回 HTTP $CODE80，请检查 nginx: systemctl status nginx"
fi

echo "==> 清理旧版本（保留最近 $KEEP_RELEASES 个）"
CURRENT_VERSION="$(readlink -f "$APP_BASE/current")"
ls -1dt "$APP_BASE"/releases/*/ 2>/dev/null | tail -n +$((KEEP_RELEASES + 1)) |
  while read -r dir; do
    [ "$(readlink -f "$dir")" = "$CURRENT_VERSION" ] && continue
    echo "    删除 $dir"
    rm -rf "$dir"
  done

echo ""
echo "==> 部署完成: $CURRENT_VERSION"
echo "    访问: http://<服务器公网IP>/"
