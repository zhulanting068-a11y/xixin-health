# 熙心健康体检 · 云端部署分支（deploy）

本分支只放云端运行所需的最小产物，供 Render 等平台直接按 Docker 构建：

| 文件 | 说明 |
|---|---|
| `Dockerfile` | 基于 `eclipse-temurin:17-jre`，按 `PORT` 环境变量监听端口，JVM 参数按 512MB 内存调优 |
| `app.jar` | 可执行 fat jar：Spring Boot 3.2.10 后端 + 静态后台页 + Vue「东软体检报告管理系统」(`/web`) |
| `README_DEPLOY.md` | 本文件 |

源码在 `master` 分支的 `熙心健康体检/` 目录，本分支由源码重新打包后更新。

## 一、Render 免费部署步骤（无需信用卡）

1. 注册 / 登录 <https://dashboard.render.com/register>（邮箱即可）。
2. 控制台点 **New → Web Service**，在仓库来源处选择 **Public Git Repository**（公开 Git 仓库），粘贴：
   `https://gitee.com/zhulanting068/xixin-health.git`
3. 按下表填写：

   | 字段 | 值 |
   |---|---|
   | Branch | `deploy` |
   | Runtime / Language | `Docker`（有 Dockerfile 时自动识别） |
   | Instance Type | `Free` |
   | Region | `Singapore`（离国内最近） |
   | Root Directory | 留空 |
   | Build Command / Start Command | 留空（使用 Dockerfile） |
   | Health Check Path | `/api/health` |

4. 点 **Create Web Service**，等待构建（拉取基础镜像 + 拷贝 jar，约 2–4 分钟）。成功后得到地址 `https://<服务名>.onrender.com`。

## 二、部署后访问入口

| 入口 | 地址 | 演示账号 |
|---|---|---|
| Vue「东软体检报告管理系统」医生工作台（含系统管理） | `https://<域名>/web` | `chief1/123`（医生）、`zzj/123`（系统管理，同一登录页自动识别） |
| 静态医生端 | `https://<域名>/doctor.html` | `nurse/123`、`doctor1~6/123`、`chief1~2/123` |
| 静态管理端 | `https://<域名>/admin.html` | `zzj/123` |
| 静态患者端 | `https://<域名>/` | 按 patientId 模拟登录 |
| 健康检查 | `https://<域名>/api/health` | 返回 `status: UP` |
| 小程序接口基址 | `https://<域名>` | 填到 `xixin-miniapp/app.js` 的 `apiBases[0]` 与 `apiBase` |

## 三、免费实例注意事项

- **15 分钟无请求会休眠**，再次访问冷启动约 1 分钟（浏览器会先看到 Render 加载页）；可用免费拨测（如 cron-job.org 每 5–10 分钟访问 `/api/health`）保活，750 实例小时/月 ≈ 可全天在线。
- 内存 512MB、磁盘临时性；本项目数据在内存中（`DataStore`），**重启/休眠后数据恢复为种子数据**，演示足够。
- 免费实例可能被平台随时重启；`app.jar` 已含 Vue 产物，**更新代码后需要重新构建 `app.jar` 并推送本分支**（Render 不会自动从 master 同步）。
- 免费 `*.onrender.com` 域名为 HTTPS，可直接用于小程序**真机调试/预览**（勾选不校验合法域名即可）；若上**体验版/正式版**，需在 mp.weixin.qq.com 配置 request 合法域名（一般需自有已备案域名，可后续在 Render 绑定自定义域名）。

## 四、本地复现构建（Windows / PowerShell）

```bash
cd 熙心健康体检/xixin-web
MSYS_NO_PATHCONV=1 VITE_BASE=/web/ npm run build        # 资源前缀 /web/
cp -r dist ../xixin-health/src/main/resources/static/web
cd ../xixin-health
mvn -o -Dmaven.repo.local=e:/repository clean package    # 生成 target/xixin-health-1.0.0.jar
```

然后把 `target/xixin-health-1.0.0.jar` 作为 `app.jar` 更新到本 `deploy` 分支并推送（打包前可先删除源码树里的 `static/web` 保持工作区干净）。
