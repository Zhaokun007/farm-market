-- ============================================================
-- 阶段11 补充：首页轮播图演示数据（素材库真实 Banner）
--
-- 目标库：farm_market（MySQL 8）
-- 依赖：先执行 20261118_demo_goods_56.sql（关联苹果/大米/玉米商品）
-- 说明：
--   - 图片位于 frontend/public/images/banner/，数据库存 /images/... 静态路径；
--   - 先清理旧的 /demo/banners 占位轮播，再插入 6 张真实 Banner；
--   - 本脚本可重复执行。
-- ============================================================

USE `farm_market`;

DELETE FROM `banner` WHERE `image_url` LIKE '/demo/banners/%';

INSERT INTO `banner` (`title`, `description`, `image_url`, `link_goods_id`, `sort`, `status`)
SELECT '从田间到餐桌，只差一份新鲜', '产地直发 · 农户直达 · 今日现摘',
       '/images/banner/banner-01-farmland-dawn.webp', NULL, 1, 1
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `banner` WHERE `image_url` = '/images/banner/banner-01-farmland-dawn.webp');

INSERT INTO `banner` (`title`, `description`, `image_url`, `link_goods_id`, `sort`, `status`)
SELECT '枝头熟，才下树', '烟台红富士 · 现摘现发',
       '/images/banner/banner-02-apple-orchard.webp',
       (SELECT `id` FROM `goods` WHERE `goods_name` = '烟台红富士苹果' AND `is_delete` = 0 LIMIT 1),
       2, 1
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `banner` WHERE `image_url` = '/images/banner/banner-02-apple-orchard.webp');

INSERT INTO `banner` (`title`, `description`, `image_url`, `link_goods_id`, `sort`, `status`)
SELECT '今日现摘，装满你的菜篮', '满 39 元包邮 · 坏果包赔',
       '/images/banner/banner-03-harvest-baskets.webp', NULL, 3, 1
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `banner` WHERE `image_url` = '/images/banner/banner-03-harvest-baskets.webp');

INSERT INTO `banner` (`title`, `description`, `image_url`, `link_goods_id`, `sort`, `status`)
SELECT '一方好田，一碗好饭', '五常新米 · 当季上市',
       '/images/banner/banner-04-rice-fields.webp',
       (SELECT `id` FROM `goods` WHERE `goods_name` = '五常大米' AND `is_delete` = 0 LIMIT 1),
       4, 1
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `banner` WHERE `image_url` = '/images/banner/banner-04-rice-fields.webp');

INSERT INTO `banner` (`title`, `description`, `image_url`, `link_goods_id`, `sort`, `status`)
SELECT '跟着节气吃，顺着土地种', '当季好物 · 农户自种',
       '/images/banner/banner-05-cornfield-sunset.webp',
       (SELECT `id` FROM `goods` WHERE `goods_name` = '水果玉米' AND `is_delete` = 0 LIMIT 1),
       5, 1
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `banner` WHERE `image_url` = '/images/banner/banner-05-cornfield-sunset.webp');

INSERT INTO `banner` (`title`, `description`, `image_url`, `link_goods_id`, `sort`, `status`)
SELECT '每一份农产品，都有一个农户的名字', '认识农户 · 了解产地',
       '/images/banner/banner-06-countryside-farm.webp', NULL, 6, 1
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `banner` WHERE `image_url` = '/images/banner/banner-06-countryside-farm.webp');

SELECT `id`, `title`, `description`, `image_url`, `link_goods_id`, `sort`, `status`
FROM `banner`
ORDER BY `sort`, `id`;
