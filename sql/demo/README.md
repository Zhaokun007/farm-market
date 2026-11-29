# 演示数据

本地演示用的可重复执行 SQL。**只用于本地或演示环境，不要在生产库执行。**

## 1. 文件

| 文件 | 内容 | 依赖 |
| --- | --- | --- |
| `20261121_demo_accounts.sql` | 5 个演示账号（买家 2、农户 2、管理员 1），密码均为 `123456`；按用户名判重 | `sql/farm_market.sql` 已执行 |
| `20261118_demo_goods_56.sql` | 56 件农产品演示商品（8 分类，使用素材库真实商品图）；更新现有 8 件演示商品并补插其余商品 | 先执行账号脚本；`category` 表含 8 个分类；存在 `farmer001`、`farmer002` |
| `20261117_demo_banners.sql` | 6 张首页轮播 Banner（素材库真实图 + 推荐文案），关联苹果、五常大米、水果玉米 | 先执行 56 商品脚本；`banner` 表已有 `description` 字段 |
| `20261121_cleanup_test_data.sql` | 清理本地演示库中的测试账号、测试隐藏留言、测试售后；可重复执行，只删除无业务数据的测试账号 | 仅用于已有演示库 |
| `20261125_fix_order_item_image.sql` | 修复演示订单项图片快照 404：把 `/upload/test.png` 回填为商品当前图；可重复执行 | 已有订单数据（订单 36—40） |
| `20261125_black_box_cleanup.sql` | 清理黑盒测试产生的「黑盒测试」商品及关联订单/留言；仅用于测试库，可重复执行 | 黑盒测试后可选执行 |
| `20261117_demo_goods.sql` | **已停用**，保留 Git 历史与旧订单快照图说明；请勿再执行 | — |

## 2. 新数据库初始化顺序

在项目根目录打开终端，用 MySQL 客户端执行（把密码换成自己的）：

```bash
# 1. 建表 + 8 个分类（同时包含 banner.description 字段）
mysql -u root -p --default-character-set=utf8mb4 < sql/farm_market.sql

# 2. 演示账号
mysql -u root -p --default-character-set=utf8mb4 farm_market < sql/demo/20261121_demo_accounts.sql

# 3. 56 件商品（依赖 farmer001 / farmer002）
mysql -u root -p --default-character-set=utf8mb4 farm_market < sql/demo/20261118_demo_goods_56.sql

# 4. 6 张 Banner（依赖苹果、五常大米、水果玉米商品）
mysql -u root -p --default-character-set=utf8mb4 farm_market < sql/demo/20261117_demo_banners.sql
```

> 已有旧库如果 `banner` 表没有 `description` 列，先执行
> `sql/migrations/20261118_add_banner_description.sql`，再执行 Banner 脚本。

演示账号（本地口令均为 `123456`，仅用于演示）：

| 角色 | 账号 | 密码 | 说明 |
| --- | --- | --- | --- |
| 买家 | `buyer10test` | `123456` | 演示买家，带购物车、订单、售后数据 |
| 买家 | `buyer001` | `123456` | 演示订单所有者 |
| 农户 | `farmer001` | `123456` | 果蔬/粮油/畜禽/干货商品与销售订单 |
| 农户 | `farmer002` | `123456` | 跨农户订单/售后越权验证 |
| 管理员 | `admin001` | `123456` | 管理后台全部页面 |

## 3. 已有演示库清理

当前本地演示库已执行过一次清理，执行 `20261121_cleanup_test_data.sql` 后保留的一套数据是：

```text
用户 5：buyer001、buyer10test、farmer001、farmer002、admin001
商品 56（另 1 件逻辑删除测试数据）
Banner 6
分类 8
订单 7
售后 2（已通过 1、已拒绝 1）
留言 4（正常 3、已隐藏 1）
购物车 2、地址 2
```

新库执行前 4 步即可得到 **5 个账号、56 件商品、6 张 Banner、8 个分类**；订单/售后/留言等业务数据可现场操作生成。

## 4. 图片位置与路径

- 商品图：`frontend/public/images/goods/<分类英文>/<文件名>.webp`，数据库 `image_url = /images/goods/...`。
- Banner：`frontend/public/images/banner/banner-0x-*.webp`，数据库 `image_url = /images/banner/...`。
- 分类图：`frontend/public/images/category/category-*.webp`，首页分类入口使用。
- 旧演示图 `frontend/public/demo/goods/` 保留用于历史订单项快照。

## 5. 素材来源

图片来自 Pexels / Pixabay，逐张来源见 [素材清单](../../docs/assets/素材清单.md)，许可说明见 [来源与许可](../../docs/assets/来源与许可.md)。

启动与完整环境说明见 [部署文档](../../docs/deployment.md)。
