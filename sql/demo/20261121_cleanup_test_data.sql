-- ============================================================
-- 清理本地演示库中的测试数据（答辩前执行）
--
-- 目标库：farm_market
-- 清理内容：
--   1. 无任何业务数据的测试账号：farmer01、buyer01、admin01、stale01；
--   2. 测试隐藏留言「这是一条用于测试隐藏功能的留言」；
--   3. 测试售后记录（reason='详细'，无处理说明）。
--
-- 保留：
--   - 5 个演示账号（buyer001、buyer10test、farmer001、farmer002、admin001）；
--   - 56 件商品、6 张 Banner、8 个分类；
--   - 阶段9 的 5 张状态演示订单、阶段11 的 2 张演示订单；
--   - 正常留言、已通过/已拒绝的售后示例、演示购物车与地址。
--
-- 可重复执行；不会删除有订单/留言/地址/购物车/售后引用的账号。
-- ============================================================

USE `farm_market`;

-- 1. 测试账号（有业务数据的账号即使同名也不会被删除）
DELETE u
FROM `user` u
WHERE u.`username` IN ('farmer01', 'buyer01', 'admin01', 'stale01')
  AND NOT EXISTS (SELECT 1 FROM `orders` o WHERE o.`buyer_id` = u.`id` OR o.`farmer_id` = u.`id`)
  AND NOT EXISTS (SELECT 1 FROM `message` m WHERE m.`user_id` = u.`id`)
  AND NOT EXISTS (SELECT 1 FROM `address` a WHERE a.`user_id` = u.`id`)
  AND NOT EXISTS (SELECT 1 FROM `cart` c WHERE c.`buyer_id` = u.`id`)
  AND NOT EXISTS (SELECT 1 FROM `after_sale` s WHERE s.`buyer_id` = u.`id` OR s.`farmer_id` = u.`id`);

-- 2. 测试隐藏留言
DELETE FROM `message`
WHERE `content` = '这是一条用于测试隐藏功能的留言'
  AND `status` = 1;

-- 3. 测试售后记录（保留已通过/已拒绝的演示售后）
DELETE FROM `after_sale`
WHERE `reason` = '详细'
  AND `handle_remark` IS NULL;

-- 4. 校验
SELECT
  (SELECT COUNT(*) FROM `user`) AS users,
  (SELECT COUNT(*) FROM `goods` WHERE `is_delete` = 0) AS goods,
  (SELECT COUNT(*) FROM `banner`) AS banners,
  (SELECT COUNT(*) FROM `category`) AS categories,
  (SELECT COUNT(*) FROM `orders`) AS orders,
  (SELECT COUNT(*) FROM `after_sale`) AS after_sales,
  (SELECT COUNT(*) FROM `message`) AS messages,
  (SELECT COUNT(*) FROM `cart`) AS carts,
  (SELECT COUNT(*) FROM `address`) AS addresses;
