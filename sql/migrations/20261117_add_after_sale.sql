-- ============================================================
-- 阶段11：订单售后申请
--
-- 目标库：farm_market（MySQL 8）
-- 说明：
--   - 买家对已付款（1 待发货 / 2 已发货 / 3 已完成）的订单发起售后；
--   - 当前只提供买家申请与查询，农户/管理员处理接口留待后续阶段；
--   - 本脚本可重复执行（CREATE TABLE IF NOT EXISTS）。
-- ============================================================

USE `farm_market`;

CREATE TABLE IF NOT EXISTS `after_sale` (
  `id` INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键id',
  `order_id` INT NOT NULL COMMENT '订单id',
  `order_no` VARCHAR(32) NOT NULL COMMENT '订单号（冗余方便查）',
  `buyer_id` INT NOT NULL COMMENT '买家id',
  `farmer_id` INT NOT NULL COMMENT '农户id',
  `type` VARCHAR(20) NOT NULL COMMENT 'REFUND仅退款 / RETURN退货退款 / OTHER其他问题',
  `reason` VARCHAR(200) NOT NULL COMMENT '售后原因',
  `status` TINYINT DEFAULT 0 COMMENT '0待处理 1已处理 2已拒绝',
  `handle_remark` VARCHAR(200) DEFAULT NULL COMMENT '处理说明',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  KEY `idx_order` (`order_id`),
  KEY `idx_buyer` (`buyer_id`),
  KEY `idx_farmer` (`farmer_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='订单售后申请表';

-- 校验：应返回 1 行
SELECT COUNT(*) AS after_sale_table FROM information_schema.tables
WHERE table_schema = 'farm_market' AND table_name = 'after_sale';
