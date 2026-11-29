# CodeVault 生产部署文档

> 本文档记录 CodeVault（代码片段复习系统）在生产服务器上的完整部署位置、部署逻辑与运维操作。  
> 最后更新：2026-01（部署完成，端到端验证通过）

---

## 一、服务器信息

| 项目        | 值                                       |
| --------- | --------------------------------------- |
| 网站域名      | `codevault.tuotuomiao.cn`（已解析到服务器）          |
| 公网 IP     | `8.152.208.16`                          |
| 宝塔面板      | `https://8.152.208.16:27351/xiaoyi`     |
| 面板账号 / 密码 | `XiaoYi` / `XiaoYi`                     |
| 系统        | Ubuntu 22.04                            |
| 内存        | 1.6 GB（小内存，JVM 已做限制）                    |
| 磁盘剩余      | 约 7.2 GB                                |
| SSH       | 22 端口，密钥认证（私钥在 `deploy/ssh/id_ed25519`） |

> SSH 私钥已注入服务器 `/root/.ssh/authorized_keys`，本地用私钥即可直连：
>
> ```bash
> ssh -i deploy/ssh/id_ed25519 root@8.152.208.16
> ```

---

## 二、访问入口

| 入口     | 地址                                      |
| ------ | --------------------------------------- |
| 网站首页   | `http://codevault.tuotuomiao.cn/`        |
| 后端 API | `http://codevault.tuotuomiao.cn/api/...` |

> SSL 证书申请后，将切换为 `https://codevault.tuotuomiao.cn/`。

**初始数据状态**：数据库为空库，无任何预置账号（已移除 admin 测试账号）与预置数据，首次访问请自行注册账号。

---

## 三、核心服务与配置

### 1. MySQL（宿主机原生，非 Docker）

| 项目      | 值                                              |
| ------- | ---------------------------------------------- |
| 版本      | MySQL 8.4.x（宝塔安装）                              |
| 监听      | `127.0.0.1:3306`                               |
| 数据库     | `codevault`                                    |
| 专用账号    | `codevault`                                    |
| 专用账号密码  | `见 /etc/systemd/system/codevault.service`                           |
| root 密码 | 未改动（宝塔 `default.db` 记录为 `admin`，但当前 root 直连被拒） |

> 说明：为安全起见，应用使用专用账号 `codevault` 只访问 `codevault` 库，**未修改 root 密码**。
>
> 数据库与 Redis 密码均通过 systemd 环境变量注入，实际明文在服务器 `/etc/systemd/system/codevault.service` 的 `SPRING_DATASOURCE_PASSWORD` 与 `SPRING_DATA_REDIS_PASSWORD` 字段中。本文档不记录明文密码，需要时登录服务器查看该文件即可。

### 2. Redis（Docker 容器）

| 项目 | 值                          |
| -- | -------------------------- |
| 版本 | Redis 7（Docker 容器 `redis`） |
| 监听 | `127.0.0.1:6379`           |
| 密码 | `见 /etc/systemd/system/codevault.service`       |

### 3. 后端（Spring Boot，systemd 托管）

| 项目           | 值                                                    |
| ------------ | ---------------------------------------------------- |
| 技术栈          | Spring Boot 3.3.5 + MyBatis-Plus + Sa-Token + JDK 17 |
| 监听           | `127.0.0.1:8081`（仅本机，不对外暴露）                          |
| context-path | `/api`                                               |
| jar 路径       | `/www/codevault/codevault-server.jar`                |
| systemd 服务   | `/etc/systemd/system/codevault.service`              |
| JVM 参数       | `-Xms128m -Xmx512m -XX:MaxMetaspaceSize=160m`        |

> 后端通过 systemd 环境变量注入数据库与 Redis 认证信息，配置不含明文敏感信息。

### 4. 前端（Vue 3 静态资源，Nginx 托管）

| 项目   | 值                                                 |
| ---- | ------------------------------------------------- |
| 技术栈  | Vue 3 + Vite + Element Plus + Pinia + ECharts     |
| 部署目录 | `/www/wwwroot/codevault.tuotuomiao.cn/`（站点根目录）       |
| 构建产物 | `dist/`（index.html + assets/）                     |
| 站点配置 | `/www/server/panel/vhost/nginx/codevault.tuotuomiao.cn.conf` |

---

## 四、部署架构与逻辑

```
浏览器
   │
   ▼
Nginx (80/443)  ── 站点 codevault.tuotuomiao.cn
   │
   ├─ location /        → try_files $uri $uri/ /index.html   (Vue SPA history 模式)
   │                        └─ 前端静态资源 /www/wwwroot/codevault.tuotuomiao.cn/
   │
   └─ location /api/    → proxy_pass http://127.0.0.1:8081    (后端，context-path /api)
                            └─ Spring Boot 后端 (127.0.0.1:8081)
                                   ├─ MySQL 127.0.0.1:3306 (codevault 库)
                                   └─ Redis 127.0.0.1:6379
```

**关键设计点：**

1. **前端 SPA 路由**：`try_files ... /index.html` 让 `/login`、`/snippet` 等前端路由刷新时不 404。
2. **后端只监听 127.0.0.1**：不对外暴露 8081 端口，所有请求统一走 nginx 反代，安全且便于加 SSL。
3. **API 前缀对齐**：前端生产构建 `VITE_API_BASE_URL=/api`，nginx `location /api/` 反代到后端（后端 context-path 也是 `/api`，proxy_pass 不带路径重写，保证路径完整传递）。
4. **鉴权**：Sa-Token，token 通过请求头 `satoken` 传递，密码 BCrypt 哈希存储。
5. **数据隔离**：所有片段/复习日志带 `user_id` 列，按登录用户隔离数据。

---

## 五、服务器文件位置总览

| 位置                                                              | 说明                  |
| --------------------------------------------------------------- | ------------------- |
| `/www/wwwroot/codevault.tuotuomiao.cn/`                         | 前端站点根目录（dist 内容）    |
| `/www/codevault/codevault-server.jar`                           | 后端可执行 jar           |
| `/www/codevault/logs/app.log`                                   | 后端运行日志              |
| `/www/codevault/start.sh`                                       | 手动启动脚本（备选）          |
| `/www/codevault/stop.sh`                                        | 手动停止脚本（备选）          |
| `/etc/systemd/system/codevault.service`                         | 后端 systemd 服务单元     |
| `/www/server/panel/vhost/nginx/codevault.tuotuomiao.cn.conf`    | nginx 站点配置          |
| `/www/server/panel/vhost/nginx/codevault.tuotuomiao.cn.conf.bak_codevault` | 站点配置备份              |
| `/root/.ssh/authorized_keys`                                    | SSH 公钥（已注入本地私钥对应公钥） |

---

## 六、运维操作指引

### 1. 查看后端状态

```bash
systemctl status codevault
```

### 2. 查看后端日志（实时）

```bash
tail -f /www/codevault/logs/app.log
```

### 3. 重启后端

```bash
systemctl restart codevault
```

### 4. 停止 / 启动后端

```bash
systemctl stop codevault
systemctl start codevault
```

### 5. 更新前端（发布新版本）

```bash
# 1. 本地构建（在 codevault-web 目录）
pnpm install && pnpm run build

# 2. 打包 dist 上传服务器（可用宝塔文件管理或 scp）
#    目标目录：/www/wwwroot/codevault.tuotuomiao.cn/
#    解压覆盖 index.html 与 assets/ 即可

# 3. 无需重启后端，前端是纯静态资源，覆盖即生效
```

### 6. 更新后端（发布新版本）

```bash
# 1. 本地打包（在 codevault-server 目录）
mvn clean package -DskipTests

# 2. 上传新的 jar 覆盖
#    /www/codevault/codevault-server.jar

# 3. 重启服务
systemctl restart codevault
```

### 7. 验证服务是否健康

```bash
# 前端首页
curl -I http://127.0.0.1/ -H "Host: codevault.tuotuomiao.cn"

# 后端（返回业务 JSON 即正常）
curl -X POST http://127.0.0.1/api/auth/login \
  -H "Host: codevault.tuotuomiao.cn" \
  -H "Content-Type: application/json" \
  -d '{"username":"x","password":"x"}'
```

---

## 七、SSL 证书申请步骤

> 你只需在宝塔面板操作，证书申请由面板自动完成。

1. 登录宝塔面板 `https://8.152.208.16:27351/xiaoyi`
2. 进入「网站」→ 找到站点 `codevault.tuotuomiao.cn` → 点击「设置」
3. 进入「SSL」标签页
4. 选择「Let's Encrypt」或「宝塔 SSL」→ 点击「申请」
   - 域名 `codevault.tuotuomiao.cn` 已解析到 `8.152.208.16`（A 记录），可直接申请
5. 申请成功后，勾选「强制 HTTPS」，保存
6. 浏览器访问 `https://codevault.tuotuomiao.cn/` 验证

> 申请成功后，nginx 的 80 端口会自动跳转 443，无需手动改代码；后端反代路径 `/api/` 不受影响。

---

## 八、⚠️ 已知注意事项

### 1. MySQL systemd 服务异常（重要）

**现象**：MySQL 当前由 `mysqld_safe` 手动拉起，端口 3306 正常监听、业务正常，但 `systemctl status mysqld` 显示 `active (exited)` 而非 `active (running)`。

**影响**：服务器重启后，MySQL 可能不会自动启动，需要手动拉起。

**手动恢复方法**（服务器重启后若发现后端连不上数据库，执行）：

```bash
# 方法一：尝试 systemd 启动
systemctl start mysqld
systemctl status mysqld

# 方法二：若方法一无效，手动拉起（宝塔 MySQL 二进制路径以实际为准）
nohup /www/server/mysql/bin/mysqld_safe \
  --defaults-file=/etc/my.cnf --user=mysql \
  > /tmp/mysql_safe.log 2>&1 &

# 验证端口
ss -tlnp | grep 3306
```

> 建议：在宝塔面板「软件商店 → MySQL → 设置」中确认「开机启动」为开启状态，或联系服务器提供商确认。

### 2. 内存限制

服务器仅 1.6 GB 内存，后端 JVM 已限制 `-Xmx512m`。请勿随意调大堆内存，避免 OOM。Redis（Docker）与 MySQL 也占用内存，同时运行时内存余量有限。

### 3. 端口暴露

- 对外只开放 `80`、`443`（SSL 后）、`27351`（宝塔面板）。
- 后端 `8081`、MySQL `3306`、Redis `6379` 均只监听 `127.0.0.1`，**不要**在防火墙放行这些端口。

---

## 九、本地部署产物说明

`deploy/` 目录下提供了两套部署方案，当前线上使用的是 **方案 A（宝塔宿主机原生部署）**：

| 文件                        | 说明                                    |
| ------------------------- | ------------------------------------- |
| `schema_codevault.sql`    | 生产建表脚本（含 `user_id` 数据隔离列）             |
| `nginx.conf`              | 独立部署时可用的 nginx 配置（与宝塔站点配置等效）          |
| `Dockerfile.server`       | 后端镜像（JDK 17，需先 `mvn package` 产出 jar）  |
| `Dockerfile.web`          | 前端多阶段构建镜像（Node 构建 + Nginx 托管）         |
| `docker-compose-prod.yml` | 全栈 Docker 编排（MySQL + Redis + 后端 + 前端） |
| `docker-compose.yml`      | 本地开发用中间件（只起 MySQL/Redis）              |
| `ssh/id_ed25519`          | 服务器 SSH 私钥（**勿泄露、勿提交 Git**）           |

### 方案 B：Docker 全栈部署（备选，未在线上使用）

如果未来换到一台全新服务器、不走宝塔，可用 docker-compose 一键拉起：

```bash
# 1. 先本地打包后端 jar（在 codevault-server 目录）
mvn clean package -DskipTests

# 2. 在项目根目录启动
cd /path/to/CodeVault
MYSQL_ROOT_PASSWORD=你的强密码 \
REDIS_PASSWORD=你的强密码 \
docker compose -f deploy/docker-compose-prod.yml up -d --build
```

> 注意：`docker-compose-prod.yml` 默认 MySQL/Redis 用 root 账号 + 占位密码，上线前**务必**替换 `changeme_strong_pwd`。

---

## 十、敏感信息清单（请妥善保管）

| 项目         | 值                                                        |
| ---------- | -------------------------------------------------------- |
| 网站域名       | `codevault.tuotuomiao.cn`                                  |
| 宝塔面板       | `https://8.152.208.16:27351/xiaoyi`（`XiaoYi` / `XiaoYi`） |
| MySQL 专用账号 | `codevault` / `见 /etc/systemd/system/codevault.service`                       |
| Redis 密码   | `见 /etc/systemd/system/codevault.service`                                     |
| SSH 私钥     | `deploy/ssh/id_ed25519`                                  |

> ⚠️ 上述密码与私钥属于敏感信息，请勿提交到 Git 仓库、勿公开分享。
