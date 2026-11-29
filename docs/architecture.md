# 系统架构

## 1. 总体结构

```mermaid
flowchart TB
    subgraph Client["浏览器"]
        A["买家前台"]
        B["农户工作台"]
        C["管理后台"]
    end

    subgraph Frontend["Vue 3 单页应用"]
        R["Vue Router + 路由守卫"]
        P["Pinia 登录态"]
        X["Axios 请求封装"]
    end

    subgraph Backend["Spring Boot 2.7"]
        F["JWT 拦截器"]
        CT["Controller 层"]
        SV["Service 层"]
        MP["MyBatis-Plus Mapper"]
        CFG["统一返回 / 异常 / 分页 / CORS"]
        AI["AI 导购 SSE"]
    end

    DB[("MySQL 8<br/>farm_market")]
    FS[("本地上传目录")]
    LLM["OpenAI 兼容大模型"]

    A --> R
    B --> R
    C --> R
    R --> P
    R --> X
    X -->|"HTTP /api"| F
    F --> CT
    CT --> SV
    SV --> MP
    MP --> DB
    SV --> FS
    SV --> AI
    AI --> LLM
    CFG -.-> CT
```

前端是一个 Vue 3 单页应用，按路由划分为买家、农户、管理员三套布局。开发环境由 Vite 代理 `/api` 和 `/upload` 到后端；生产环境可用 Nginx 做同样的反向代理。

后端是单体 Spring Boot 应用，按 `controller → service → mapper` 分层，统一返回 `{ code, msg, data }`。JWT 放在请求头 `token` 中，由拦截器解析后写入登录上下文。

## 2. 角色与权限

| 角色 | 标识 | 可见入口 | 关键限制 |
| --- | --- | --- | --- |
| 买家 | `buyer` | 首页、商品、购物车、订单、售后、留言、个人中心、AI 导购 | 只能操作自己的购物车、地址、订单、售后和留言 |
| 农户 | `farmer` | 农户工作台、商品管理、销售订单、售后、留言回复 | 只能维护自己的商品，只能处理自家商品的订单/留言/售后 |
| 管理员 | `admin` | 管理后台全部菜单 | 商品审核、分类、用户、全量订单、售后、留言、Banner、统计 |
| 游客 | 未登录 | 首页、商品列表/详情、公开留言、AI 导购 | 不能加购、下单、查看订单或进入工作台 |

前端路由守卫只负责体验层拦截，真正的权限和资源归属校验由后端完成。

## 3. 后端模块

```text
com.example.farm
├── controller/      REST 接口（用户、商品、购物车、订单、售后、留言、统计、AI...）
├── service/         业务接口
│   └── impl/        业务实现（事务、库存、状态流转、权限校验）
├── mapper/          MyBatis-Plus Mapper
├── entity/          数据库实体
├── dto/             请求参数
├── vo/              响应视图对象
├── config/          JWT、CORS、MyBatis、上传、WebClient、Jackson
├── interceptor/     登录拦截器
├── context/         当前登录用户上下文
├── common/          统一返回、异常、分页
├── utils/           JWT、上传、Excel 等工具
└── ai/              限流、内容安全、AI 客户端
```

## 4. 数据模型

数据库名为 `farm_market`，共 11 张表：

| 表 | 用途 |
| --- | --- |
| `user` | 用户账号、角色、状态、头像、最后登录时间 |
| `category` | 商品分类 |
| `goods` | 商品、价格、库存、销量、审核状态、上下架 |
| `cart` | 购物车 |
| `address` | 买家地址簿 |
| `orders` | 订单主表（按农户拆单） |
| `order_item` | 订单明细与商品快照 |
| `order_log` | 订单状态流转日志 |
| `message` | 商品留言与农户回复 |
| `banner` | 首页轮播 |
| `after_sale` | 退款/售后单 |

字段和状态以 [数据字典](../公共规范/数据字典.md) 为唯一来源。

## 5. 订单状态流转

```mermaid
stateDiagram-v2
    [*] --> 待付款: 创建订单（按农户拆单、扣库存）
    待付款 --> 已取消: 买家取消 / 超时
    待付款 --> 待发货: 买家付款
    待发货 --> 已发货: 农户发货
    已发货 --> 已完成: 买家确认收货
    待发货 --> 已取消: 取消并回补库存
    已发货 --> 售后中: 买家申请售后
    售后中 --> 已完成: 售后通过
    售后中 --> 已发货: 售后拒绝
```

创建订单时按农户拆成多个订单，扣减库存并用订单日志记录；取消订单时回补库存。并发下单通过数据库条件更新/事务控制避免超卖。

## 6. 安全设计

- JWT 放在 `token` 请求头；登录拦截器校验签名和有效期。
- 角色校验：`/admin/**` 仅管理员，`/farmer/**` 仅农户；买家接口要求登录。
- 资源归属：商品、订单、留言、售后等写操作校验 `farmerId` / `userId` 是否属于当前用户。
- 密码使用 BCrypt 存储；注册只允许买家/农户，管理员由数据库初始化。
- 统一异常处理，避免把堆栈返回给前端。
- 已知开发配置（JWT 默认密钥、CORS 通配、SQL 日志）必须在生产前收口，见 [SECURITY.md](../SECURITY.md)。

## 7. AI 导购

前端用 `EventSource` 调用 `/api/ai/chat`，后端通过 `WebClient` 调用 OpenAI 兼容接口并以 SSE 返回：

- `content`：增量文本
- `done`：结束
- `error`：错误提示

未配置 `AI_API_KEY` 时返回降级提示，不影响商品、购物车、订单等主链路。后端还实现了按 IP 的轻量限流和基础内容安全过滤；生产环境建议改用 Redis 限流和独立内容安全服务。

## 8. 部署拓扑

```mermaid
flowchart LR
    U["用户浏览器"] --> N["Nginx / HTTPS"]
    N -->|"静态文件"| V["frontend/dist"]
    N -->|"/api、/upload"| S["Spring Boot :8080"]
    S --> DB[("MySQL 8")]
    S --> FS[("上传目录")]
    S --> LLM["大模型服务"]
```

本地开发用 Vite 5173 + Spring Boot 8080 + MySQL 3306；生产建议 Nginx 托管 `frontend/dist`，反向代理 `/api` 和 `/upload` 到后端，数据库和上传目录独立备份。详见 [部署文档](deployment.md)。
