# CodeVault 码仓

一个只属于你个人的「代码片段 + 逐行注解」学习库。记不住 API 就存进来，一行一行啃下来，配合间隔复习把常用代码焊进肌肉记忆。

## 它能做什么

- 速查库：按 Java / Python / Vue3 三语言、分类、标签、收藏、掌握度多条件筛选与全文搜索
- 逐行注解：每一行代码都能单独写「这一行在干什么」，有注解的行带标记
- 复习模式：固定间隔调度（忘了 1 天 / 想起 2 天 / 太简单 3 天），今天该复习什么一眼看全，一键打分
- 数据看板：片段总数、连续打卡、语言分布、掌握度分布、学习曲线
- 全局速查：任意页面 `Ctrl + K` 秒搜，支持标题、标签、说明、代码全文
- 自研高亮：不引第三方高亮库，Java / Python / Vue 三种语法按 token 正则上色

## 技术栈

| 层 | 技术 |
| :--- | :--- |
| 前端 | Vue 3（组合式 API） + Vite + TypeScript + Element Plus + Pinia + ECharts + Sass + TailwindCSS |
| 后端 | Spring Boot 3.3 + MyBatis-Plus + MySQL 8 + Redis 7 + Knife4j |
| 数据 | Python 3（requests + BeautifulSoup）抓取开源仓库解析导入 |

全部来自技术栈白名单，无白名单外依赖。

## 目录结构

```text
CodeVault/
├── codevault-server/        # Spring Boot 后端 端口 8081 上下文 /api
├── codevault-web/           # Vue3 前端 端口 5173
├── codevault-importer/      # Python 数据导入器
├── sql/                     # 建表脚本
├── deploy/                  # docker-compose 与部署配置
└── README.md
```

## 快速开始

### Docker Desktop 本地运行（Windows）

在项目根目录运行 `docker compose up -d --wait`，四个容器健康后打开 [CodeVault 码仓](http://127.0.0.1:15173/)。首次注册前请先配置发件邮箱。运行 `docker compose stop` 可停止服务并保留数据卷。

前后端在本机构建，容器只读挂载 JAR 和 dist。新工作区需先在根目录创建下方的 `.env`，将两处 `CHANGE_ME` 分别替换为不同的随机值。该文件仅供本机使用，请保留它以便连接已有数据卷。

项目根目录 `.env`

```dotenv
# Docker Desktop 组合基础配置和本地覆盖配置
COMPOSE_FILE=deploy/docker-compose-prod.yml;deploy/docker-compose.desktop.yml
COMPOSE_PROJECT_NAME=codevault
MYSQL_ROOT_PASSWORD=CHANGE_ME
REDIS_PASSWORD=CHANGE_ME
CODEVAULT_MYSQL_IMAGE=mysql:8.0
# 163 发件配置，在本机填写完整邮箱和 SMTP 专用授权码
MAIL_HOST=smtp.163.com
MAIL_PORT=465
MAIL_USERNAME=
MAIL_PASSWORD=
```

#### 邮箱注册、登录与找回密码

在 163 邮箱开启 SMTP 服务。在项目根目录的 `.env` 填写 `MAIL_USERNAME` 和 `MAIL_PASSWORD`，密码项使用客户端授权码。请勿把授权码提交到 Git 或发送到聊天。保存后在项目根目录执行 `docker compose up -d --wait --no-build --force-recreate codevault-server codevault-web` 使环境变量生效并刷新反向代理。用 IDE 启动时把同名变量填入运行环境。

选择「立即注册」，输入邮箱、密码和图中四位字符，点「获取验证码」，再输入收到的六位数字并提交。图片有效期 2 分钟，使用一次后失效。邮件码 5 分钟内有效，连续输错 5 次失效。同一邮箱、同一用途的发信间隔为 60 秒，重发成功后请使用最新邮件。注册成功会自动登录，后续使用邮箱和密码登录。

在[登录页](http://127.0.0.1:15173/login)选择「忘记密码？」，填写注册邮箱和图片验证码，点击「获取验证码」。仅已注册邮箱会收到重置邮件，页面对所有邮箱显示相同的提示。输入六位邮箱验证码，设置并确认新密码，点击「重置密码」后使用新密码重新登录。新密码长度为 6 到 32 位，须与原密码不同。重置成功后，旧密码和该账号所有设备的旧登录会话立即失效。

重置和注册共用发件设置、图片验证规则与发送总量限制。两种邮件的验证码和回执不能混用，重置凭证只能成功使用一次。收不到重置邮件时，请核对注册邮箱、垃圾邮件箱和服务端 SMTP 配置。

未填写发件配置时，系统会拒绝发送验证码。验证码只通过邮件送达，不写入日志或返回给页面。

#### 旧版数据库

新库由 `sql/01_schema.sql` 初始化。旧版空用户表在切换版本前执行 `deploy/migrate_user_email.sql`，仅将登录列和唯一索引改为邮箱，保留用户 ID 和关联表。脚本遇到已有用户将跳过，此时请保留旧服务，先核实账号对应的邮箱并完成迁移。

#### 构建应用

首次构建或源码更新后，在项目根目录使用 PowerShell 7、JDK 17 或 21、Node 20 和 pnpm 10 执行以下命令。

```powershell
# CodeVault 根目录，构建成功后再挂载产物并重建应用容器
mvn -B -f codevault-server/pom.xml package &&
    pnpm --dir codevault-web install --frozen-lockfile --config.node-linker=hoisted --config.package-import-method=copy &&
    pnpm --dir codevault-web run build &&
    docker compose up -d --wait --force-recreate --no-build codevault-server codevault-web
```

下面的分步流程适合在 IDE 里单独运行前后端，与上面的 Docker Desktop 方式二选一。

### 1. 起中间件（MySQL + Redis）

```bash
cd CodeVault/deploy
docker compose up -d
```

首次启动会自动执行 `sql/01_schema.sql` 建库建表。

- MySQL：127.0.0.1:3307，库 codevault，root / codevault2026
- Redis：127.0.0.1:6390，密码 codevault2026

### 2. 起后端

```bash
cd CodeVault/codevault-server
mvn -q -B clean package -DskipTests
java -jar target/codevault-server-1.0.0.jar
```

接口文档：http://127.0.0.1:8081/api/doc.html

### 3. 起前端

```bash
cd CodeVault/codevault-web
pnpm install
pnpm dev
```

打开终端中 Vite 输出的 Local 地址。默认端口为 5173，若被占用，Vite 会自动选择其他可用端口。

`pnpm dev` 默认把 `/api` 转发给独立启动的后端 `http://127.0.0.1:8081`。使用 Docker Desktop 运行后端时，在 `codevault-web/.env.development.local` 中设置 `CODEVAULT_API_TARGET=http://127.0.0.1:15173`，然后启动开发服务。改回独立后端时清空此变量并重启 Vite。该设置仅用于本机开发，不影响前端生产构建。

### 4. 导入数据（可选）

```bash
cd CodeVault/codevault-importer
pip install -r requirements.txt
python importer.py      # 抓取 python-cheatsheet 与 awesome-cheatsheets 约 400 条
python seed_vue3.py     # 导入 29 条手写 Vue3 组合式 API 片段
```

导入是幂等的，重复执行不会产生重复数据。

## 数据来源（技术栈内开源项目）

| 源 | 语言 | 内容 |
| :--- | :--- | :--- |
| gto76/python-cheatsheet | Python | 综合速查 338 条 |
| LeCoupa/awesome-cheatsheets | Python / Java | 语法速查 69 条 |
| 手写种子 | Vue3 | 组合式 API 高频片段 29 条 |

## 核心接口

认证接口以 `/api` 为前缀，返回 `BaseResponse<T>`，仅 `code === 0` 表示成功。错误原因见 `description`。

| 方法 | 路径 | 请求字段 | 成功时的 data |
| --- | --- | --- | --- |
| GET | /auth/captcha | 无 | captchaId、image（PNG 数据地址） |
| POST | /auth/email-code | email、captchaId、captchaCode | verificationId、retryAfter、expiresIn（时长单位为秒） |
| POST | /auth/register | email、password、verificationId、emailCode | token、user（id、email、createdAt） |
| POST | /auth/password-reset/email-code | email、captchaId、captchaCode | verificationId、retryAfter、expiresIn（时长单位为秒） |
| POST | /auth/password-reset | email、verificationId、emailCode、newPassword | null，需使用新密码重新登录 |
| POST | /auth/login | email、password | token、user（id、email、createdAt） |
| GET | /auth/me | 请求头 satoken | id、email、createdAt |
| POST | /auth/logout | 请求头 satoken | null |

业务接口使用同一前缀，并通过 `satoken` 请求头携带登录令牌。

| 方法 | 路径 | 说明 |
| :--- | :--- | :--- |
| GET | /snippet/page | 分页查询片段 |
| GET | /snippet/{id} | 片段详情含行注解 |
| POST | /snippet | 新增片段 |
| PUT | /snippet | 修改片段 |
| POST | /snippet/import | 批量导入 幂等 |
| PUT | /snippet/{id}/lines | 单独保存行注解 |
| GET | /review/due | 今日待复习 |
| POST | /review/submit | 提交复习结果 |
| GET | /stat/overview | 看板概览 |
| GET | /stat/trend | 学习曲线 |
| GET | /search/quick | 关键词速查 |
| GET | /search/hot | 热门搜索词 |
