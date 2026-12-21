# 06 云端部署指南（免费托管 Render · Docker）

> 适用场景：没有云服务器，希望把后端 + 网页端发布成公网 HTTPS 地址，让**任意网络下的手机真机**和**电脑浏览器**都能访问。
> 小程序真机调试可把云端地址填入 `xixin-miniapp/app.js` 的 `apiBases[0]`，与内网穿透（第 05 篇 10.1 节）互为备份。

## 1. 部署架构

一个 Docker 容器同时提供三类访问（同源，无跨域）：

| 路径 | 内容 |
|---|---|
| `/`、`/doctor.html`、`/admin.html` | 原有静态患者端 / 医生端 / 系统管理页 |
| `/web` → 302 `/web/index.html` | Vue3「东软体检报告管理系统」医生工作台（含系统管理） |
| `/api/**` | Spring Boot REST 接口（小程序、Vue、静态页共用） |

- 镜像：`eclipse-temurin:17-jre`；JVM 参数按免费实例 512MB 调优（`-Xmx256m -XX:MaxMetaspaceSize=96m -XX:+UseSerialGC -Xss512k`，本地实测常驻约 133MB）。
- 端口：读取环境变量 `PORT`（Render 默认注入 10000），本地运行回退 8091。
- 代码位置：`master` 分支为源码；**`deploy` 分支**只含 `Dockerfile`、`app.jar`、`README_DEPLOY.md`，供 Render 直接拉取构建。

## 2. Render 部署步骤（免费、无需信用卡）

1. 打开 <https://dashboard.render.com/register> 用邮箱注册并验证（如页面加载慢可多等几秒）。
2. 控制台 **New → Web Service**，仓库来源选择 **Public Git Repository**，粘贴：
   `https://gitee.com/zhulanting068/xixin-health.git`
3. 填写：

   | 字段 | 值 |
   |---|---|
   | Branch | `deploy` |
   | Runtime | `Docker` |
   | Instance Type | `Free` |
   | Region | `Singapore` |
   | Root Directory | 留空 |
   | Build / Start Command | 留空（走 Dockerfile） |
   | Health Check Path | `/api/health` |
   | Environment Variables | 无需必填（可选 `DEEPSEEK_API_KEY` 启用真实 AI，不填自动降级本地规则引擎） |

4. 点 **Create Web Service**，等 2–4 分钟构建完成，得到 `https://<服务名>.onrender.com`。
5. 验证：浏览器打开 `https://<域名>/api/health` 返回 `status: UP`；打开 `https://<域名>/web` 进入登录页，用 `chief1/123`（医生）或 `zzj/123`（系统管理）登录。

## 3. 小程序接入云端地址

1. 把 `xixin-miniapp/app.js` 的 `apiBases` 第一项与 `apiBase` 改为 `https://<域名>`；局域网 IP 与 `localhost` 保留在后作为回退（`utils/request.js` 会依次尝试）。
2. 微信开发者工具重新「编译」→「真机调试」，勾选「不校验合法域名」，手机任意网络（5G / 其他 Wi-Fi）均可登录。
3. 该地址是 HTTPS，真机调试阶段无需备案域名；若要发布**体验版/正式版**，需在 mp.weixin.qq.com 配置 request 合法域名（建议绑定自己的已备案域名到 Render 自定义域名）。

## 4. 免费实例限制与应对

| 限制 | 说明 | 应对 |
|---|---|---|
| 15 分钟无流量休眠 | 再次访问冷启动约 1 分钟，期间请求会等待或失败 | 用免费拨测（cron-job.org / UptimeRobot）每 5–10 分钟访问 `/api/health` 保活；小程序侧失败会自动回退内网穿透地址 |
| 750 实例小时/月 | 全天在线约 744 小时，单服务刚好够用 | 不要在同一工作区创建多个常驻免费服务 |
| 512MB 内存 / 临时磁盘 | 重启或休眠后内存仓储恢复为种子数据 | 演示场景可接受；正式使用需接 MySQL 并改持久化 |
| 平台可能随时重启免费实例 | — | 演示前先访问一次 `/api/health` 预热 |
| 仅部署 `deploy` 分支 | 推 `master` 不会自动更新线上 | 按第 5 节重新打包并推送 `deploy` 分支（`deploy` 为 Public 仓库匿名可拉） |

## 5. 更新线上版本（重新打包并推送 deploy 分支）

```bash
# 1) 前端以 /web/ 前缀构建并放入后端静态目录
cd 熙心健康体检/xixin-web
MSYS_NO_PATHCONV=1 VITE_BASE=/web/ npm run build
rm -rf ../xixin-health/src/main/resources/static/web && cp -r dist ../xixin-health/src/main/resources/static/web

# 2) 离线重新打包（13 个单测随包执行）
cd ../xixin-health
mvn -o -Dmaven.repo.local=e:/repository clean package

# 3) 用新 jar 更新 deploy 分支（保持源码树干净：改完可删除 static/web）
#    参考实现：临时克隆仓库 -> checkout --orphan deploy -> 放入 Dockerfile / app.jar / README_DEPLOY.md -> push origin deploy
```

## 6. 常见问题

- **构建失败**：多为 Render 拉取基础镜像或 Gitee 克隆偶发超时，在 Deploys 页点 **Manual Deploy → Clear build cache & deploy** 重试即可。
- **首次打开很慢**：免费实例处于休眠，等待约 1 分钟；先访问 `/api/health` 看到 `UP` 再演示。
- **手机仍进不去**：确认 `apiBases[0]` 已改成 `https://<域名>` 且在开发者工具重新编译；用手机浏览器打开 `https://<域名>/api/health` 验证。
- **管理端与医生端**：同一套「东软体检报告管理系统」，`/web` 登录页只有一个医生入口，管理员 `zzj` 自动识别进入并显示「系统管理」菜单。
