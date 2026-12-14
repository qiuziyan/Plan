#!/usr/bin/env bash
# =============================================================
# Growth Tracker - H2 数据库备份脚本
# 采用「短暂停服 -> tar 打包 data 目录 -> 恢复服务」的稳妥方式，
# 停机时间通常仅数秒。备份保留 30 天。
# 用法：bash backup.sh
# =============================================================
set -euo pipefail

APP_BASE="/opt/growth-tracker"
BACKUP_DIR="$APP_BASE/backups"
KEEP_DAYS=30

if [ "$(id -u)" -ne 0 ]; then
  echo "[ERROR] 请使用 root 用户执行本脚本" >&2
  exit 1
fi

STAMP="$(date +%Y%m%d-%H%M%S)"
BACKUP_FILE="$BACKUP_DIR/growthdb-$STAMP.tar.gz"

echo "==> 停止后端服务"
systemctl stop growth-tracker

BACKUP_FAILED=0
if ! tar -czf "$BACKUP_FILE" -C "$APP_BASE" data; then
  BACKUP_FAILED=1
fi

echo "==> 恢复后端服务"
systemctl start growth-tracker

if [ "$BACKUP_FAILED" -eq 1 ]; then
  echo "[ERROR] 备份失败" >&2
  exit 1
fi

echo "==> 备份完成: $BACKUP_FILE ($(du -h "$BACKUP_FILE" | cut -f1))"

# 清理 30 天前的旧备份
find "$BACKUP_DIR" -name 'growthdb-*.tar.gz' -mtime +"$KEEP_DAYS" -delete 2>/dev/null || true
