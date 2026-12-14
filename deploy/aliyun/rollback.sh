#!/usr/bin/env bash
# =============================================================
# Growth Tracker - 回滚脚本
# 将应用切换到上一个发布版本并重启服务
# 用法：bash rollback.sh          # 交互确认
#       bash rollback.sh --yes    # 跳过确认
# =============================================================
set -euo pipefail

APP_BASE="/opt/growth-tracker"

if [ "$(id -u)" -ne 0 ]; then
  echo "[ERROR] 请使用 root 用户执行本脚本" >&2
  exit 1
fi

CURRENT="$(readlink -f "$APP_BASE/current")"

PREVIOUS="$(ls -1dt "$APP_BASE"/releases/*/ 2>/dev/null |
  while read -r d; do
    [ "$(readlink -f "$d")" != "$CURRENT" ] && { echo "$d"; break; }
  done)"

if [ -z "$PREVIOUS" ]; then
  echo "[ERROR] 没有可回滚的历史版本（$APP_BASE/releases 为空）" >&2
  exit 1
fi

echo "当前版本: $CURRENT"
echo "回滚目标: $(readlink -f "$PREVIOUS")"

if [ "${1:-}" != "--yes" ]; then
  read -r -p "确认回滚? [y/N] " CONFIRM
  case "$CONFIRM" in
    y|Y) ;;
    *) echo "已取消"; exit 0 ;;
  esac
fi

ln -sfn "$PREVIOUS" "$APP_BASE/current"
echo "==> 重启服务"
systemctl restart growth-tracker

echo "==> 等待服务就绪"
for i in $(seq 1 30); do
  CODE="$(curl -s -o /dev/null -w '%{http_code}' http://127.0.0.1:8080/api/auth/me || true)"
  if [ "$CODE" = "200" ] || [ "$CODE" = "401" ] || [ "$CODE" = "403" ]; then
    echo "    服务已就绪 (HTTP $CODE)"
    echo "==> 回滚完成: $(readlink -f "$APP_BASE/current")"
    exit 0
  fi
  sleep 1
done
echo "[ERROR] 服务启动超时，请检查: journalctl -u growth-tracker -n 50" >&2
exit 1
