# 远程部署说明

## 服务器布局

- 后端 JAR：`/opt/growth-tracker/backend/growth-tracker-1.0.0.jar`
- 后端数据：`/opt/growth-tracker/backend/data/growthdb.mv.db`
- 前端静态文件：`/opt/growth-tracker/frontend`
- 部署配置：`/opt/growth-tracker/deploy`
- Nginx 站点配置：`/etc/nginx/conf.d/growth.conf`
- systemd 单元：`/etc/systemd/system/growth-tracker.service`

后端仅监听 `127.0.0.1:8080`，由 Nginx 把 `/api` 反向代理过去。H2 控制台没有对外暴露。

## 常用命令

```bash
systemctl status growth-tracker
systemctl restart growth-tracker
journalctl -u growth-tracker -f

systemctl status nginx
systemctl restart nginx
```

## 重新部署

在本地重新构建后端和前端：

```powershell
cd F:\ChatGPT\Project
.\start-project.ps1 -Rebuild
cd frontend
npm.cmd run build
```

重新生成部署包：

```powershell
tar.exe -czf deploy/staging/frontend.tar.gz -C frontend/dist .
Copy-Item backend/target/growth-tracker-1.0.0.jar deploy/staging/
tar.exe -czf deploy/deploy-bundle.tar.gz -C deploy/staging .
```

上传并执行：

```powershell
scp deploy/deploy-bundle.tar.gz root@服务器IP:/root/deploy-bundle.tar.gz
ssh root@服务器IP "mkdir -p /opt/growth-tracker/deploy && tar -xzf /root/deploy-bundle.tar.gz -C /opt/growth-tracker/deploy && bash /opt/growth-tracker/deploy/remote-setup.sh"
```
