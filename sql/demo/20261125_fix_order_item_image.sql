-- ============================================================
-- 修复演示订单项图片快照指向不存在文件的问题
--
-- 背景：
--   订单项 goods_image 是下单时的图片快照。阶段9 演示订单 36—40
--   的快照仍是 /upload/test.png，但该文件已不存在（D:/farm/upload
--   下没有 test.png），买家端/管理端订单详情只能显示占位字母。
--
-- 处理：
--   把快照回填为商品当前图片（苹果 → /images/goods/fruit-veg/apple-red.webp）。
--   静态素材随前端 public 一起发布，不依赖本机上传目录，换机/换库不会再 404。
--
-- 目标库：farm_market（仅本地/演示库，不要在生产库执行）
-- 可重复执行：再次执行更新 0 行即表示已修复。
-- ============================================================

USE `farm_market`;

UPDATE `order_item` oi
JOIN `goods` g ON g.`id` = oi.`goods_id`
SET oi.`goods_image` = g.`image_url`
WHERE oi.`goods_image` = '/upload/test.png'
  AND g.`image_url` IS NOT NULL
  AND g.`image_url` <> '';

-- 核对：下面查询应返回 0 行
SELECT oi.`id`, oi.`order_id`, oi.`goods_name`, oi.`goods_image`
FROM `order_item` oi
WHERE oi.`goods_image` = '/upload/test.png';
