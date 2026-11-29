# 部署文档

## 1. 环境要求

| 工具 | 版本 | 说明 |
| --- | --- | --- |
| JDK | 8 | 项目按 Java 8 编译 |
| Maven | 3.8+ | 后端构建 |
| MySQL | 8.0 | 字符集 `utf8mb4` |
| Node.js | 18+ | 前端构建；CI 使用 18 |
| npm | 9+ | 前端包管理 |

默认端口：MySQL `3306`、后端 `8080`、前端开发服务器 `5173`。

## 2. 本地启动

### 2.1 初始化数据库

```bash
mysql -u root -p --default-character-set=utf8mb4 < sql/farm_market.sql

mysql -u root -p --default-character-set=utf8mb4 farm_market < sql/demo/20261121_demo_accounts.sql
mysql -u root -p --default-character-set=utf8mb4 farm_market < sql/demo/20261118_demo_goods_56.sql
mysql -u root -p --default-character-set=utf8mb4 farm_market < sql/demo/20261117_demo_banners.sql
```

已有旧库按 `sql/migrations/` 中的日期顺序执行增量脚本。

### 2.2 配置敏感项

优先级从高到低：

1. 环境变量：`DB_USERNAME`、`DB_PASSWORD`、`JWT_SECRET`、`AI_API_KEY`、`UPLOAD_PATH`
2. `backend/config/application-local.yml`（已被 `.gitignore` 忽略）

```yaml
spring:
  datasource:
    username: root
    password: 你的 MySQL 密码

farm:
  jwt:
    secret: 一个足够长的随机字符串

ai:
  api-key: 你的 AI Key
  base-url: https://api.deepseek.com/v1/chat/completions
  model: deepseek-chat
```

### 2.3 启动后端

```bash
cd backend
mvn spring-boot:run
```

或先打包再运行：

```bash
cd backend
mvn -B -DskipTests package
java -jar target/farm-0.0.1-SNAPSHOT.jar
```

验证：

```bash
curl http://localhost:8080/api/category/list
```

### 2.4 启动前端

```bash
cd frontend
npm ci
npm run dev
```

打开 <http://localhost:5173>。Vite 已配置 `/api`、`/upload` 代理到 `http://localhost:8080`。

## 3. 生产构建

```bash
# 后端
cd backend
mvn -B -DskipTests package
# 产物：backend/target/farm-0.0.1-SNAPSHOT.jar

# 前端
cd frontend
npm ci
npm run build
# 产物：frontend/dist/
```

## 4. Nginx 示例

```nginx
server {
    listen 80;
    server_name example.com;

    root /var/www/farm-market;
    index index.html;

    # Vue Router history 模式回退
    location / {
        try_files $uri $uri/ /index.html;
    }

    location /api/ {
        proxy_pass http://127.0.0.1:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }

    location /upload/ {
        proxy_pass http://127.0.0.1:8080;
    }

    # 上传文件较大时按需调整
    client_max_body_size 10m;
}
```

## 5. 运行注意事项

- `UPLOAD_PATH` 默认是 `D:/farm/upload/`，Linux/macOS 建议改成 `/var/lib/farm-market/upload/` 或对象存储。
- AI 接口是 SSE 长连接，Nginx 需要允许流式响应；如果使用 CDN/网关，确认不要缓冲 `text/event-stream`。
- 生产环境必须设置独立的 `JWT_SECRET`，限制 CORS 来源，关闭 MyBatis SQL 控制台日志。
- 演示账号 `123456` 必须在公网部署前删除或重置。
- 后端是单体应用，当前没有分布式会话、Redis 限流或对象存储；多实例部署前需要补齐。

## 6. 上线检查清单

- [ ] 数据库已备份，`utf8mb4` 字符集正确
- [ ] `JWT_SECRET`、`DB_PASSWORD`、`AI_API_KEY` 均来自环境变量或未入库的本地配置
- [ ] CORS 只允许真实前端域名
- [ ] MyBatis SQL 日志已关闭
- [ ] 上传目录已独立、可写、有备份策略
- [ ] 演示账号和演示订单已清理
- [ ] HTTPS、限流、日志和监控已配置
- [ ] 依赖漏洞已按 [SECURITY.md](../SECURITY.md) 处理
- [ ] 前后端构建产物与实际部署版本一致

## 7. 常见问题

| 现象 | 排查 |
| --- | --- |
| 后端启动报数据库连接失败 | 检查 MySQL 是否运行、`DB_PASSWORD` 是否正确、`farm_market` 是否已创建 |
| 前端接口 404 | 确认后端 8080 已启动，Vite 代理未加 rewrite |
| 图片 404 | 确认 `UPLOAD_PATH` 存在，或图片使用的是 `frontend/public/images` 静态素材 |
| 登录后立即 401 | 检查 `token` 请求头、`JWT_SECRET` 是否前后一致 |
| AI 无回复 | 检查 `AI_API_KEY`、`AI_BASE_URL`、`AI_MODEL`；未配置时属预期降级 |
| 上传失败 | 检查上传目录权限、文件大小（默认单文件 5MB、请求 10MB） |
