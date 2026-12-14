#!/usr/bin/env bash
set -euo pipefail

APP_DIR="/opt/growth-tracker"
BACKEND_DIR="$APP_DIR/backend"
FRONTEND_DIR="$APP_DIR/frontend"
DEPLOY_DIR="$APP_DIR/deploy"
JAR_NAME="growth-tracker-1.0.0.jar"

dnf install -y java-17-openjdk-headless nginx

mkdir -p "$BACKEND_DIR" "$FRONTEND_DIR" "$DEPLOY_DIR"

install -m 0755 "$DEPLOY_DIR/$JAR_NAME" "$BACKEND_DIR/$JAR_NAME"
tar -xzf "$DEPLOY_DIR/frontend.tar.gz" -C "$FRONTEND_DIR"

id -u growth >/dev/null 2>&1 || useradd --system --no-create-home --shell /sbin/nologin growth
chown -R growth:growth "$APP_DIR"

install -m 0644 "$DEPLOY_DIR/nginx-main.conf" /etc/nginx/nginx.conf
install -m 0644 "$DEPLOY_DIR/nginx-growth.conf" /etc/nginx/conf.d/growth.conf
install -m 0644 "$DEPLOY_DIR/growth-tracker.service" /etc/systemd/system/growth-tracker.service

if [ "$(getenforce 2>/dev/null || true)" = "Enforcing" ]; then
    setsebool -P httpd_can_network_connect 1 || true
    chcon -Rt httpd_sys_content_t "$FRONTEND_DIR" || true
fi

nginx -t
systemctl daemon-reload
systemctl enable nginx
systemctl restart nginx
systemctl enable growth-tracker
systemctl restart growth-tracker

firewall-cmd --permanent --add-service=http 2>/dev/null || true
firewall-cmd --reload 2>/dev/null || true

echo "DEPLOY_DONE"
