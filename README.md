# 助农集市 · 农村农产品线上展销平台

> 面向农户、买家和管理员的三端农产品线上展销平台。  
> A three-role agricultural products marketplace built with Spring Boot and Vue 3.

[![CI](https://github.com/Zhaokun007/farm-market/actions/workflows/ci.yml/badge.svg)](https://github.com/Zhaokun007/farm-market/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)
[![Java](https://img.shields.io/badge/Java-8-orange.svg)](https://www.java.com/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-2.7.18-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Vue](https://img.shields.io/badge/Vue-3.5-42b883.svg)](https://vuejs.org/)
[![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1.svg)](https://www.mysql.com/)

![首页](docs/screenshots/home.png)

## 项目简介

助农集市是一个前后端分离的农产品电商演示项目，覆盖「农户发布 → 管理员审核 → 买家下单 → 农户发货 → 买家收货/售后」的完整链路。项目包含买家前台、农户工作台和管理后台三套界面，并接入 JWT 鉴权、图片上传、订单 Excel 导出和 SSE 流式 AI 导购。

项目定位是**学习与演示**，适合用来学习 Spring Boot + Vue 3 全栈开发、权限隔离和订单状态流转；不宣称可以直接用于生产环境。生产部署前请阅读 [SECURITY.md](SECURITY.md)。

## 功能

### 买家

- 注册 / 登录、浏览商品、分类筛选、关键词搜索、排序、分页
- 商品详情、同类推荐、留言、加入购物车
- 地址簿、按农户拆单结算、下单、付款、取消、确认收货
- 退款 / 售后申请与进度查看
- 我的留言、个人资料与头像、修改密码
- AI 智能导购 / 客服（SSE 流式输出，可降级）

### 农户

- 工作台概览：商品数、销量、收入、待发货、待处理售后
- 商品发布 / 编辑 / 图片上传 / 上下架 / 逻辑删除
- 销售订单、发货、订单 Excel 导出
- 售后处理、商品留言回复

### 管理员

- 用户列表、封禁 / 解封
- 商品审核、农户商品查看、批量维护
- 分类管理（删除前校验商品引用）
- 全量订单、农户订单、售后处理
- 留言管理 / 隐藏
- Banner 管理
- 数据统计：概览、订单状态分布、近 7 日趋势、销量排行

### 通用能力

- JWT 登录态、角色路由守卫、资源归属校验
- 统一返回结构、全局异常处理、分页、跨域配置
- 图片上传与静态资源映射
- 响应式布局（桌面 / 平板 / 手机宽度）

## 界面预览

| 首页 | 商品详情 |
| --- | --- |
| ![首页](docs/screenshots/home.png) | ![商品详情](docs/screenshots/goods-detail.png) |

| AI 导购 | 管理后台统计 |
| --- | --- |
| ![AI 导购](docs/screenshots/ai.png) | ![管理后台统计](docs/screenshots/admin-stats.png) |

| 农户工作台 | 我的订单 |
| --- | --- |
| ![农户工作台](docs/screenshots/farmer-goods.png) | ![我的订单](docs/screenshots/order.png) |

### 移动端

<p align="center">
  <img src="docs/screenshots/mobile-home.png" width="280" alt="移动端首页">
</p>

## 技术栈

| 层 | 选型 |
| --- | --- |
| 后端 | Java 8、Spring Boot 2.7.18、Spring MVC、MyBatis-Plus 3.5.3.1 |
| 数据库 | MySQL 8.0、HikariCP |
| 鉴权 | JWT、自定义拦截器、BCrypt |
| 导出 / AI | EasyExcel 3.3.2、Spring WebClient、SSE、OpenAI 兼容接口 |
| 前端 | Vue 3.5、Vite 6、Element Plus 2.14、Pinia 4、Vue Router 4、Axios、Sass |
| 构建 | Maven 3.8+、npm 9+ |

## 系统架构

```mermaid
flowchart LR
    B["浏览器<br/>Vue 3 + Element Plus"] -->|"/api、/upload"| V["Vite 开发服务器<br/>或 Nginx"]
    V --> S["Spring Boot 2.7<br/>Controller / Service / Mapper"]
    S --> DB[("MySQL 8<br/>farm_market")]
    S --> FS[("本地上传目录")]
    S --> AI["OpenAI 兼容大模型<br/>DeepSeek 等"]
```

后端按包分层：`controller`（接口）、`service` + `service/impl`（业务）、`mapper`（数据访问）、`entity/dto/vo`（模型）、`config`（JWT、CORS、MyBatis、上传、AI）、`interceptor` / `utils` / `common`（基础设施）。

## 快速开始

### 1. 环境要求

| 工具 | 版本 |
| --- | --- |
| JDK | 8（项目按 Java 8 编译） |
| Maven | 3.8+ |
| MySQL | 8.0 |
| Node.js | 18+（项目在 18.20.8 验证；长期建议 22 LTS） |
| npm | 9+ |

> Node 18 下 `npm ci` 可能对 `@vueuse/core` 等新版本传递依赖提示 engine warning；`npm run build` 已在 Node 18.20.8 验证通过。长期建议升级到 Node 22 LTS。

### 2. 初始化数据库

在项目根目录执行：

```bash
mysql -u root -p --default-character-set=utf8mb4 < sql/farm_market.sql

mysql -u root -p --default-character-set=utf8mb4 farm_market < sql/demo/20261121_demo_accounts.sql
mysql -u root -p --default-character-set=utf8mb4 farm_market < sql/demo/20261118_demo_goods_56.sql
mysql -u root -p --default-character-set=utf8mb4 farm_market < sql/demo/20261117_demo_banners.sql
```

初始化后应得到 8 个分类、56 件商品、6 张 Banner 和 5 个演示账号。演示 SQL 只用于本地/演示环境，不要在生产库执行。

### 3. 启动后端

```bash
cd backend
cp config/application-local.yml.example config/application-local.yml
# Windows PowerShell 可用：
# Copy-Item config/application-local.yml.example config/application-local.yml
# 编辑 config/application-local.yml，把 password 改成你的 MySQL 密码
mvn spring-boot:run
```

不使用本地配置文件时，也可以用环境变量：

```bash
# macOS / Linux
export DB_PASSWORD='你的 MySQL 密码'
export JWT_SECRET='一个足够长的随机字符串'
mvn spring-boot:run

# Windows PowerShell
$env:DB_PASSWORD = '你的 MySQL 密码'
$env:JWT_SECRET = '一个足够长的随机字符串'
mvn spring-boot:run
```

后端默认监听 `http://localhost:8080`，接口前缀为 `/api`。

### 4. 启动前端

```bash
cd frontend
npm ci
npm run dev
```

打开 <http://localhost:5173>。Vite 会把 `/api` 和 `/upload` 代理到 `http://localhost:8080`。

### 5. 演示账号

| 角色 | 账号 | 密码 | 说明 |
| --- | --- | --- | --- |
| 买家 | `buyer001` | `123456` | 演示订单 |
| 买家 | `buyer10test` | `123456` | 购物车、订单、售后演示 |
| 农户 | `farmer001` | `123456` | 商品、订单、留言、售后 |
| 农户 | `farmer002` | `123456` | 跨农户越权测试 |
| 管理员 | `admin001` | `123456` | 全量后台功能 |

> 以上账号仅用于本地演示。部署到公网前必须删除或重置这些账号，并设置独立的 `JWT_SECRET`。

## 配置

| 变量 | 默认值 | 说明 |
| --- | --- | --- |
| `DB_USERNAME` | `root` | MySQL 用户名 |
| `DB_PASSWORD` | 空 | MySQL 密码；建议放本地配置或环境变量 |
| `JWT_SECRET` | 开发默认值 | JWT 签名密钥；生产必须覆盖 |
| `AI_API_KEY` | 空 | OpenAI 兼容接口的 API Key；不填时 AI 功能降级 |
| `AI_BASE_URL` | DeepSeek 接口 | 可填完整地址或根地址 |
| `AI_MODEL` | `deepseek-chat` | 模型名 |
| `UPLOAD_PATH` | `D:/farm/upload/` | 上传文件目录；Linux/macOS 建议改为 `./upload/` |
| `VITE_API_BASE_URL` | `/api` | 前端接口前缀 |
| `VITE_ASSET_BASE_URL` | 空 | 图片静态资源前缀；走 `/upload` 代理时留空 |

更完整的配置说明见 [部署文档](docs/deployment.md) 和 `backend/src/main/resources/application.yml`。

## 目录结构

```text
.
├── backend/                  # Spring Boot 后端
│   ├── config/               # 本地配置示例（真实配置被 .gitignore 忽略）
│   ├── src/main/java/com/example/farm/
│   │   ├── controller/       # REST 接口
│   │   ├── service/          # 业务接口与实现
│   │   ├── mapper/           # MyBatis-Plus Mapper
│   │   ├── entity/ dto/ vo/  # 数据模型
│   │   ├── config/           # JWT、CORS、MyBatis、上传、AI 配置
│   │   └── interceptor/      # 登录拦截器
│   └── pom.xml
├── frontend/                 # Vue 3 前端
│   ├── src/api/              # 接口封装
│   ├── src/views/            # 页面（admin/、farmer/ 子目录）
│   ├── src/layout/           # 前台 / 后台 / 农户布局
│   ├── src/components/       # 通用组件
│   ├── src/router/           # 路由与守卫
│   ├── src/store/            # Pinia 登录态
│   └── src/styles/           # 主题与全局样式
├── sql/                      # 建库、迁移、演示数据
├── 公共规范/                  # API 契约、数据字典、错误码、前端约定
└── docs/                     # 架构、部署、截图、素材许可
```

## 文档

- [系统架构](docs/architecture.md)
- [本地部署与上线建议](docs/deployment.md)
- [API 契约](公共规范/接口约定.md)
- [数据字典](公共规范/数据字典.md)
- [错误码](公共规范/错误码.md)
- [前端约定](公共规范/前端约定.md)
- [图片素材来源与许可](docs/assets/来源与许可.md)
- [第三方依赖与素材声明](THIRD_PARTY_NOTICES.md)
- [安全策略](SECURITY.md)
- [贡献指南](CONTRIBUTING.md)
- [贡献者行为准则](CODE_OF_CONDUCT.md)

## 构建与测试

```bash
# 后端打包
cd backend
mvn -B -DskipTests package

# 前端生产构建
cd frontend
npm ci
npm run build
```

当前仓库没有自动化单元测试，GitHub Actions 只做后端打包和前端构建。业务回归主要通过手工流程和接口脚本完成。

## 安全与已知限制

- 这是课程/演示项目，**不是生产级电商系统**，没有经过安全审计、压测和高可用验证。
- 后端使用 Spring Boot 2.7 / JDK 8，前端使用 Node 18，均处于或接近维护末期；依赖中仍有已知安全告警，升级路线见 [SECURITY.md](SECURITY.md)。
- 默认 JWT 密钥、CORS 通配、MyBatis SQL 控制台日志和 Windows 上传路径都是开发配置，上线前必须收口。
- 演示账号密码均为 `123456`，只用于本地体验。
- AI 导购依赖外部大模型服务，未配置 Key 时会降级；内容安全和限流只是基础实现。

## 许可

- 代码与原创文档：[MIT License](LICENSE)
- 图片素材：Pexels License / Pixabay Content License，逐张来源见 [素材清单](docs/assets/素材清单.md)
- 第三方依赖：遵循各自上游许可，详见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)

## 致谢

感谢 Pexels、Pixabay 的摄影师提供演示图片，感谢 Spring Boot、Vue、Element Plus、MyBatis-Plus、EasyExcel 等开源项目。也感谢项目组成员在需求、开发、测试和文档工作中的协作。

---

如果这个项目对你有帮助，欢迎 Star、提 Issue 或提交 PR。
