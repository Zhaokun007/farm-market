# 助农集市 · 前端

Vue 3 + Vite + Element Plus + Pinia + Vue Router 实现的前端工程，按角色分为买家前台、农户工作台和管理后台。

## 技术栈

| 依赖 | 版本 | 用途 |
| --- | --- | --- |
| Vue | 3.5 | 组合式 API + `<script setup>` |
| Vite | 6 | 开发服务器与生产构建 |
| Element Plus | 2.14 | UI 组件，主色覆盖为助农绿 `#10b981` |
| Pinia | 4 | 登录态（token / userInfo） |
| Vue Router | 4 | 路由与全局守卫 |
| Axios | 1.x | 统一请求封装 |
| Sass | 1.99 | 主题定制与页面样式 |

## 常用命令

```bash
npm ci             # 按 lockfile 安装依赖
npm run dev        # 开发服务器 http://localhost:5173
npm run build      # 生产构建到 dist/
npm run preview    # 预览构建产物
```

启动前请确保后端已经在 `http://localhost:8080` 运行，否则接口会提示无法连接后端。

## 目录结构

```text
frontend/
├── index.html                 # 入口 HTML
├── vite.config.js             # @ 别名；/api、/upload 代理到 8080
├── public/
│   ├── images/                # Banner、商品图、分类图
│   └── favicon / 图标
└── src/
    ├── main.js                # 应用入口
    ├── App.vue                # 根组件
    ├── api/                   # 接口封装
    ├── components/            # 通用组件
    ├── composables/           # 组合式函数
    ├── layout/                # FrontLayout / AdminLayout / FarmerLayout
    ├── router/index.js        # 路由表 + 登录/角色守卫
    ├── store/user.js          # token / userInfo
    ├── styles/                # Element Plus 主题与全局样式
    ├── utils/                 # Axios、常量、格式化工具
    └── views/                 # 页面（admin/、farmer/ 子目录）
```

## 关键约定

1. **请求前缀**：Axios `baseURL = '/api'`，开发环境由 Vite 代理到 `http://localhost:8080`，不做 rewrite。
2. **登录请求头**：后端要求 `token: <JWT>`，不是 `Authorization: Bearer`。
3. **响应结构**：`{ code, msg, data }`，HTTP 状态通常仍是 200，前端按 body 的 `code` 判断。
4. **401/403**：401 清理登录态并跳登录；403 提示后端的无权限消息。
5. **图片地址**：上传图返回 `/upload/yyyyMMdd/uuid.ext`，由 Vite/Nginx 代理；素材图使用 `/images/...`。
6. **主题**：Element Plus 组件按需引入，主色通过 `src/styles/element/index.scss` 的 CSS 变量覆盖。
7. **路由守卫**：`/admin/**` 仅管理员，`/farmer/**` 仅农户，`/cart`、`/order` 等需要登录。前端守卫只负责体验，最终权限由后端校验。
8. **AI 流式对话**：`/ai` 用 `EventSource` 消费 `/api/ai/chat`，按 `content / done / error` 处理事件。

## 环境变量

复制 `.env.example` 为 `.env.local`（已被 git 忽略）按需覆盖：

- `VITE_API_BASE_URL`：接口前缀，默认 `/api`（走代理）。
- `VITE_ASSET_BASE_URL`：图片静态资源前缀，默认空（走 `/upload` 代理）。

项目启动、数据库初始化和演示账号见仓库根目录 [README](../README.md) 与 [部署文档](../docs/deployment.md)。
