-- ============================================================
-- 清理阶段12 全链路黑盒测试产生的临时数据
--
-- 目标：删除商品名以「黑盒测试」开头的商品及其关联订单/留言；
--       商品使用逻辑删除（is_delete=1），订单/留言物理删除。
--
-- 注意：
--   1. 仅用于本地/演示库，不要在生产库执行；
--   2. 会删除这些商品关联的订单、订单明细、状态日志、留言和购物车条目；
--   3. 可重复执行；执行后商品恢复为逻辑删除状态。
--   4. 上传目录中的测试图片不会被 SQL 删除，可按需手工清理。
-- ============================================================

USE `farm_market`;

START TRANSACTION;

CREATE TEMPORARY TABLE `tmp_bb_goods` AS
SELECT `id` FROM `goods` WHERE `goods_name` LIKE '黑盒测试%';

CREATE TEMPORARY TABLE `tmp_bb_orders` AS
SELECT DISTINCT `order_id` FROM `order_item`
WHERE `goods_id` IN (SELECT `id` FROM `tmp_bb_goods`);

DELETE FROM `order_log`
WHERE `order_id` IN (SELECT `order_id` FROM `tmp_bb_orders`);

DELETE FROM `order_item`
WHERE `order_id` IN (SELECT `order_id` FROM `tmp_bb_orders`);

DELETE FROM `orders`
WHERE `id` IN (SELECT `order_id` FROM `tmp_bb_orders`);

DELETE FROM `message`
WHERE `goods_id` IN (SELECT `id` FROM `tmp_bb_goods`);

DELETE FROM `cart`
WHERE `goods_id` IN (SELECT `id` FROM `tmp_bb_goods`);

UPDATE `goods`
SET `is_delete` = 1
WHERE `id` IN (SELECT `id` FROM `tmp_bb_goods`);

DROP TEMPORARY TABLE `tmp_bb_orders`;
DROP TEMPORARY TABLE `tmp_bb_goods`;

COMMIT;

-- 核对：不应再有未删除的「黑盒测试」商品
SELECT `id`, `goods_name`, `audit_status`, `is_delete`
FROM `goods`
WHERE `goods_name` LIKE '黑盒测试%';
