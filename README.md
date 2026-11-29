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

访问：http://localhost:5173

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
