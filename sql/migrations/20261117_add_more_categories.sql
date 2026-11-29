-- ============================================================
-- 阶段10：分类补充为 8 类
--
-- 目标库：farm_market（MySQL 8）
-- 背景：
--   原建库脚本只初始化了 4 个分类（果蔬、粮油、畜禽、干货），
--   首页分类卡片按 8 类展示，这里补充：水产、茶叶、花卉、蜂蜜。
-- 说明：
--   - 按分类名判重，可重复执行，不会产生重复分类；
--   - 只插入分类，不动商品数据和表结构；
--   - 新分类暂无商品，前台筛选会显示空态，后续上架商品即可。
-- ============================================================

USE `farm_market`;

INSERT INTO `category` (`category_name`, `sort`)
SELECT '水产', 5
WHERE NOT EXISTS (SELECT 1 FROM `category` WHERE `category_name` = '水产');

INSERT INTO `category` (`category_name`, `sort`)
SELECT '茶叶', 6
WHERE NOT EXISTS (SELECT 1 FROM `category` WHERE `category_name` = '茶叶');

INSERT INTO `category` (`category_name`, `sort`)
SELECT '花卉', 7
WHERE NOT EXISTS (SELECT 1 FROM `category` WHERE `category_name` = '花卉');

INSERT INTO `category` (`category_name`, `sort`)
SELECT '蜂蜜', 8
WHERE NOT EXISTS (SELECT 1 FROM `category` WHERE `category_name` = '蜂蜜');

-- 校验：应返回 8 条分类
SELECT `id`, `category_name`, `sort`
FROM `category`
ORDER BY `sort`;
