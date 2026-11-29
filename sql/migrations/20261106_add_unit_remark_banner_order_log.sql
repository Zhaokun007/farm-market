-- ============================================================
-- 阶段1额外优化迁移脚本
-- 适用：已在目标库执行过基础版 farm_market.sql 的开发库
-- 变更：
--   1. goods 增加 unit 计量单位
--   2. order_item 增加 unit 快照
--   3. orders 增加 remark 买家备注
--   4. 新增 banner 轮播图表
--   5. 新增 order_log 订单状态流转日志表
-- 说明：本脚本只执行一次，不删除已有数据。
-- ============================================================

USE `farm_market`;

ALTER TABLE `goods`
  ADD COLUMN `unit` VARCHAR(20) DEFAULT '份' COMMENT '计量单位：斤/箱/袋/份' AFTER `price`;

ALTER TABLE `order_item`
  ADD COLUMN `unit` VARCHAR(20) DEFAULT '份' COMMENT '下单时单位快照' AFTER `single_price`;

ALTER TABLE `orders`
  ADD COLUMN `remark` VARCHAR(200) DEFAULT NULL COMMENT '买家备注' AFTER `address`;

CREATE TABLE IF NOT EXISTS `banner` (
  `id` INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键id',
  `title` VARCHAR(100) DEFAULT NULL COMMENT '标题',
  `image_url` VARCHAR(255) NOT NULL COMMENT '图片地址',
  `link_goods_id` INT DEFAULT NULL COMMENT '跳转商品id，可空',
  `sort` INT DEFAULT 0 COMMENT '排序，越小越靠前',
  `status` TINYINT DEFAULT 1 COMMENT '1启用 0禁用',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='首页轮播图表';

CREATE TABLE IF NOT EXISTS `order_log` (
  `id` INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键id',
  `order_id` INT NOT NULL COMMENT '订单id',
  `order_no` VARCHAR(32) NOT NULL COMMENT '订单编号（冗余方便查）',
  `from_status` TINYINT DEFAULT NULL COMMENT '变更前状态',
  `to_status` TINYINT NOT NULL COMMENT '变更后状态',
  `operator_id` INT DEFAULT NULL COMMENT '操作人id',
  `operator_role` VARCHAR(20) DEFAULT NULL COMMENT '操作人角色',
  `remark` VARCHAR(200) DEFAULT NULL COMMENT '备注，如驳回理由/取消原因',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  KEY `idx_order` (`order_id`),
  KEY `idx_order_no` (`order_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='订单状态流转日志表';

-- 迁移自检
SELECT
  (SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = 'farm_market' AND table_name = 'goods' AND column_name = 'unit') AS goods_unit,
  (SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = 'farm_market' AND table_name = 'order_item' AND column_name = 'unit') AS order_item_unit,
  (SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = 'farm_market' AND table_name = 'orders' AND column_name = 'remark') AS orders_remark,
  (SELECT COUNT(*) FROM information_schema.tables
    WHERE table_schema = 'farm_market' AND table_name IN ('banner', 'order_log')) AS new_tables;
