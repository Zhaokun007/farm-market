# 统计口径说明

> 适用范围：`GET /api/admin/stats`、`GET /api/stats/farmer`、`GET /api/stats/goods/ranking`
> 数据来源：`user`、`goods`、`orders`、`order_item` 四张表，只读查询，不修改业务数据。
> 相关：[接口约定第 9 节](../公共规范/接口约定.md#9-统计订单导出与-ai-智能导购阶段9)、[数据字典](../公共规范/数据字典.md)、[系统架构](architecture.md)

## 1. 订单状态与统计范围

订单状态定义：

| order_status | 含义 | 是否计入订单数/销售额/收入/销量 | 说明 |
| --- | --- | --- | --- |
| 0 | 待付款 | 否 | 下单时扣库存并增加 `goods.sales`，但未付款不视为成交 |
| 1 | 待发货 | 是 | 已付款，计入 |
| 2 | 已发货 | 是 | 已付款，计入 |
| 3 | 已完成 | 是 | 已付款，计入 |
| 4 | 已取消 | 否 | 取消时已回补库存并扣回 `goods.sales` |

**统一条件**：

```sql
o.order_status IN (1, 2, 3)
```

即“已付款口径”。当前项目没有退款/退货流程，所以状态 1/2/3 不会被退回；后续若增加退款，需要同步修改本口径。

## 2. 管理员统计：`GET /api/admin/stats`

权限：token + `admin`；农户、买家、游客分别返回 `403`、`403`、`401`。

| 字段 | 类型 | 口径 | 对应 SQL |
| --- | --- | --- | --- |
| `userCount` | long | `user` 表全量用户，**含管理员和封禁用户** | `SELECT COUNT(*) FROM user` |
| `goodsCount` | long | 未逻辑删除的商品 | `SELECT COUNT(*) FROM goods WHERE is_delete = 0` |
| `orderCount` | long | 有效订单数：只算已付款口径（1/2/3），与 `totalSales` 同口径 | `SELECT COUNT(*) FROM orders WHERE order_status IN (1,2,3)` |
| `totalSales` | decimal(2) | 已付款口径订单金额合计，无数据返回 `0.00` | `SELECT COALESCE(SUM(total_price), 0) FROM orders WHERE order_status IN (1,2,3)` |

说明：

- `orderCount` 与 `totalSales` 使用同一组订单（状态 1/2/3），可以直接用“销售额 ÷ 有效订单数”算平均客单价；待付款和已取消不进入这两个数字。
- 如果看板需要“全部订单数（含待付款/已取消）”，单独用 `SELECT COUNT(*) FROM orders` 查询即可，当前接口不返回该指标。
- `userCount` 包含 `admin` 账号和 `status=0` 的封禁账号，因为二者仍是注册用户；如果产品要求“平台注册买家/农户数”，再按 `role` 或 `status` 拆分子指标。
- 金额为 `DECIMAL`，Service 统一 `setScale(2, HALF_UP)`，避免出现 `59.4` 和 `59.40` 混用。

响应示例：

```json
{
  "code": 200,
  "msg": "操作成功",
  "data": {
    "userCount": 10,
    "goodsCount": 2,
    "orderCount": 3,
    "totalSales": 59.40
  }
}
```

## 3. 农户统计：`GET /api/stats/farmer`

权限：token + `farmer`；只按当前登录 `userId` 统计，**不接受前端传 `farmerId`**，因此无法查看其他农户收入。买家、游客返回 `403`、`401`。

| 字段 | 类型 | 口径 | 对应 SQL |
| --- | --- | --- | --- |
| `myGoodsCount` | long | 自家未逻辑删除商品 | `SELECT COUNT(*) FROM goods WHERE farmer_id = ? AND is_delete = 0` |
| `mySales` | long | 自家已付款口径销量，按订单明细数量求和（不是订单数） | `SELECT COALESCE(SUM(oi.num),0) FROM order_item oi JOIN orders o ON o.id = oi.order_id WHERE o.farmer_id = ? AND o.order_status IN (1,2,3)` |
| `myIncome` | decimal(2) | 自家已付款口径收入 | `SELECT COALESCE(SUM(total_price),0) FROM orders WHERE farmer_id = ? AND order_status IN (1,2,3)` |

> 农户接口不返回订单数；需要时用 `SELECT COUNT(*) FROM orders WHERE farmer_id=? AND order_status IN (1,2,3)` 单独复算。

### 3.1 为什么销量不直接用 `goods.sales`

订单的验收口径是“下单扣库存时 `goods.sales + num`，取消订单时扣回”，因此：

- 待付款订单（状态 0）**也会**增加 `goods.sales`；
- 取消订单（状态 4）会扣回，但待付款订单不会自动扣回；
- 直接 `SUM(goods.sales)` 会得到“下单口径销量”，和“已付款口径收入”对不上。

本项目按 `order_item.num` 关联 `orders.order_status IN (1,2,3)` 统计，保证“销量、收入”两个数字来自同一批订单。测试中 5 张订单（0/1/2/3/4 各一张，每张 2 斤）的验证结果：

- 农户 `mySales = 6`、`myIncome = 59.40`，有效订单数单独 SQL 复算为 3；
- 若误用 `goods.sales`，会得到 8（5 张下单 +10，取消 -2），与收入 59.40 不匹配。

响应示例：

```json
{
  "code": 200,
  "msg": "操作成功",
  "data": {
    "myGoodsCount": 1,
    "mySales": 6,
    "myIncome": 59.40
  }
}
```

## 4. 商品销量排行：`GET /api/stats/goods/ranking?limit=10`

- 权限：白名单，游客可访问，供首页热门商品使用。
- `limit` 默认 10，服务端上限 50；小于 1 按 10，避免一次查太多。
- 只统计已付款口径订单，按 `SUM(order_item.num)` 倒序，销量相同按 `goodsId` 升序。
- 关联 `goods` 并限定 `is_delete = 0`、`audit_status = 1`、`is_sale = 1`，已删除/未审核/已下架商品不出现在榜单；商品名取 `goods` 表当前名称。
- 返回字段：`rank`（从 1 开始）、`goodsId`、`goodsName`、`salesNum`。

```sql
SELECT oi.goods_id AS goodsId, MAX(g.goods_name) AS goodsName, SUM(oi.num) AS salesNum
FROM order_item oi
INNER JOIN orders o ON o.id = oi.order_id
INNER JOIN goods g ON g.id = oi.goods_id AND g.is_delete = 0
WHERE o.order_status IN (1, 2, 3)
GROUP BY oi.goods_id
ORDER BY salesNum DESC, goodsId ASC
LIMIT ?;
```

## 5. Excel 导出

| 接口 | 权限 | 数据范围 | 可选筛选 |
| --- | --- | --- | --- |
| `GET /api/admin/order/export` | token + admin | 全量订单（所有状态） | `orderStatus`（0—4）、`orderNo`（模糊） |
| `GET /api/order/farmer/export` | token + farmer | 当前农户自己的订单（所有状态） | 无 |

- 单次最多导出 5000 条；超过返回 `400`「导出数据超过5000条，请按条件筛选后再导出」。
- 列顺序固定为：订单号、买家、农户、订单金额(元)、订单状态、收货人、联系电话、收货地址、物流单号、商品明细、下单时间、付款时间、发货时间、完成时间。
- 订单状态导出为中文文本；时间为 `yyyy-MM-dd HH:mm:ss`；商品明细格式为「商品名 x数量单位」，多商品用「；」分隔，超长截断。
- 文件名为 `订单列表_yyyyMMddHHmmss.xlsx` / `农户订单_yyyyMMddHHmmss.xlsx`，通过 `Content-Disposition` 返回。
- 未登录/越权不会返回 xlsx，而是统一 JSON（HTTP 200 + `code=401/403`）。

## 6. 可直接复算的 SQL

把 `?` 换成实际农户 id，在 Navicat 或 `mysql` 中执行，结果应与接口返回完全一致：

```sql
-- 管理员统计
SELECT COUNT(*) AS user_count FROM user;
SELECT COUNT(*) AS goods_count FROM goods WHERE is_delete = 0;
SELECT COUNT(*) AS order_count FROM orders WHERE order_status IN (1, 2, 3);
SELECT COALESCE(SUM(total_price), 0) AS total_sales
FROM orders WHERE order_status IN (1, 2, 3);

-- 全部订单数（接口不返回，需要时单独查）
SELECT COUNT(*) AS all_order_count FROM orders;

-- 农户统计（? = 农户 user.id）
SELECT COUNT(*) AS my_goods_count
FROM goods WHERE farmer_id = ? AND is_delete = 0;
SELECT COALESCE(SUM(total_price), 0) AS my_income
FROM orders WHERE farmer_id = ? AND order_status IN (1, 2, 3);
SELECT COALESCE(SUM(oi.num), 0) AS my_sales
FROM order_item oi
INNER JOIN orders o ON o.id = oi.order_id
WHERE o.farmer_id = ? AND o.order_status IN (1, 2, 3);

-- 农户有效订单数（接口不返回，只用于核对）
SELECT COUNT(*) AS my_order_count
FROM orders WHERE farmer_id = ? AND order_status IN (1, 2, 3);

-- 商品销量排行
SELECT oi.goods_id, MAX(g.goods_name) AS goods_name, SUM(oi.num) AS sales_num
FROM order_item oi
INNER JOIN orders o ON o.id = oi.order_id
INNER JOIN goods g ON g.id = oi.goods_id
    AND g.is_delete = 0 AND g.audit_status = 1 AND g.is_sale = 1
WHERE o.order_status IN (1, 2, 3)
GROUP BY oi.goods_id
ORDER BY sales_num DESC, oi.goods_id ASC
LIMIT 10;
```

> 说明：`orders`、`order_item` 没有逻辑删除字段；`goods` 有 `@TableLogic`，自定义 SQL 必须手写 `is_delete = 0`，否则会把已删除商品算进去。

## 7. 已知限制

- 没有退款/退货流程；状态 1/2/3 一旦进入即长期计入收入。
- 管理员 `orderCount` 与 `totalSales` 同口径（只算 1/2/3），接口不返回全部订单数；看板需要时单独查 `orders` 表。
- 导出最多 5000 条，超过需要先筛选；没有做异步大文件导出。
- 商品排行不包含已逻辑删除商品；商品改名后榜单显示新名称，与历史订单快照不同。
- 统计查询直接执行聚合 SQL，当前数据量下无需缓存；后续数据量大时再评估索引或缓存。
