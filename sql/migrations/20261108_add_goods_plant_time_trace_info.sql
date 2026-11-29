-- ============================================================
-- 阶段5 商品模块（上）迁移脚本
-- 适用：已执行过阶段1基础版 + 20261106 增量迁移的开发库
-- 变更：
--   1. goods 增加 plant_time 种植/采摘时间（DATE）
--   2. goods 增加 trace_info 溯源/检测信息（VARCHAR(500)）
--
-- 注意：
--   - goods.unit 已在 20261106_add_unit_remark_banner_order_log.sql 中添加，
--     本脚本不再重复添加，避免 Duplicate column name 'unit'。
--   - 本脚本只执行一次，不删除已有数据。
-- ============================================================

USE `farm_market`;

ALTER TABLE `goods`
  ADD COLUMN `plant_time` DATE DEFAULT NULL COMMENT '种植/采摘时间' AFTER `origin`,
  ADD COLUMN `trace_info` VARCHAR(500) DEFAULT NULL COMMENT '溯源/检测信息' AFTER `plant_time`;

-- 迁移自检：两个字段都应为 1
SELECT
  (SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = 'farm_market' AND table_name = 'goods' AND column_name = 'plant_time') AS goods_plant_time,
  (SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = 'farm_market' AND table_name = 'goods' AND column_name = 'trace_info') AS goods_trace_info;
