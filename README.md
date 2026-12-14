# 个人成长追踪系统

一个前后端分离的个人成长追踪工具，支持账号注册登录，每个账号拥有独立的方向、目标、措施和复盘数据。

## 远程部署

已提供服务器部署文件与说明，见 [deploy/README.md](deploy/README.md)。部署结构为：Nginx 提供前端静态资源并反向代理 `/api`，Spring Boot 后端由 systemd 托管，仅监听 `127.0.0.1:8080`。

## 目录

- `backend/`：Java 17、Spring Boot 3.2、Spring Data JPA、H2 文件库
- `frontend/`：Vue 3、Vite、TypeScript、Element Plus、Pinia、axios

## 启动

需要 JDK 17 和 Maven 3.8+。当前工作区的 `.tools/` 已放置便携式 JDK 17 和 Maven 3.9.9，可直接使用下面的命令。

推荐使用一键脚本：

```powershell
cd F:\ChatGPT\Project
.\start-project.ps1
```

需要重新构建后端时：

```powershell
.\start-project.ps1 -Rebuild
```

停止本项目的前后端服务：

```powershell
.\stop-project.ps1
```

脚本会把运行日志写入 `.runtime/logs/`，并且只停止本项目的 Java 和 Vite 进程。

也可以分别手动启动：

```powershell
# 终端 1
cd F:\ChatGPT\Project
$env:JAVA_HOME = 'F:\ChatGPT\Project\.tools\jdk17\jdk-17.0.13+11'
$env:Path = "$env:JAVA_HOME\bin;F:\ChatGPT\Project\.tools\maven\apache-maven-3.9.9\bin;$env:Path"
cd backend
mvn.cmd spring-boot:run
```

```powershell
# 终端 2
cd F:\ChatGPT\Project\frontend
npm.cmd install
npm.cmd run dev
```

打开 `http://localhost:5173`。后端 API 位于 `http://localhost:8080/api`。

首次使用请先在登录页注册账号（用户名 3-20 位，密码 6-32 位）。登录后进入「我的方向」；桌面端侧边栏底部、移动端底部栏右侧可退出登录。不同账号的数据完全隔离。

不要直接双击 `frontend/index.html`：Vite 尚未解析入口模块时，浏览器会显示空白页。必须通过开发服务器地址访问。

## 本地数据与 H2 控制台

数据文件：`backend/data/growthdb.mv.db`

H2 控制台：`http://localhost:8080/h2-console`

- JDBC URL：`jdbc:h2:file:./data/growthdb;AUTO_SERVER=TRUE;MODE=MySQL;DATABASE_TO_LOWER=TRUE`
- 用户名：`sa`
- 密码：留空

新账号默认没有任何数据，需要从空状态开始创建。升级到带登录的版本后，首次启动会自动清空旧版无归属数据；删除数据文件后重启后端会得到空数据库，需要重新注册账号。H2 控制台仅用于本地开发。

## 验证

```powershell
cd backend
mvn.cmd test

cd ..\frontend
npm.cmd run build
npm.cmd run test:ui
```

`test:ui` 会用本机 Edge 检查 `/`、方向详情和目标详情在 375 / 768 / 1440 三种宽度下的布局，并实际点击一次措施圆圈和「撤销」。脚本会自动注册 `ui_*` 测试账号并写入自检数据。

## 三档自测清单

| 宽度 | 应检查 |
| --- | --- |
| 375px | 底部单项 Tab；右下角圆形 `+`；方向单列；目标详情单列；弹窗全宽贴底；无横向滚动 |
| 768px | 底部 Tab；内容区最大 720px 居中；方向两列；目标详情单列；无横向滚动 |
| 1440px | 左侧 240px 侧边栏；底部 Tab 不再位于视口底部；主操作位于内容右上；方向三列；目标详情左右双栏且复盘右栏 sticky；无横向滚动 |

功能自测还应确认：三个页面空状态、所有删除均先确认、措施计数封顶、撤销生效、导入前再次确认覆盖、H2 控制台可打开。

认证自测还应确认：未登录访问自动跳转登录页、注册成功自动登录、错误密码有明确提示、退出后无法访问业务页面、两个账号的数据互不可见。
