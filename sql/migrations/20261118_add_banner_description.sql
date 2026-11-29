-- ============================================================
-- 阶段11 补充：Banner 增加副标题字段
--
-- 目标库：farm_market（MySQL 8）
-- 说明：
--   - 首页轮播主标题保持短句，副标题/推荐文案展示在标题下方；
--   - 本脚本只执行一次；重复执行会提示列已存在（可忽略）。
-- ============================================================

USE `farm_market`;

ALTER TABLE `banner`
  ADD COLUMN `description` VARCHAR(255) DEFAULT NULL COMMENT '副标题/推荐文案' AFTER `title`;

SELECT COLUMN_NAME, COLUMN_TYPE, COLUMN_COMMENT
FROM information_schema.columns
WHERE table_schema = 'farm_market' AND table_name = 'banner'
ORDER BY ORDINAL_POSITION;
