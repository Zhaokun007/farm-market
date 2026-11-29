-- ============================================================
-- 农村农产品线上展销平台 数据库初始化脚本（最终版）
-- 数据库：farm_market
-- 目标版本：MySQL 8.0+
--
-- 说明：
--   1. 本脚本会删除并重建 10 张业务表，适合初始化开发库。
--   2. 表结构按用户最终确认的 8 张表 + 额外优化 2 张表定义：
--      user、category、goods、cart、orders、order_item、message、address、banner、order_log
--   3. 本设计不建数据库外键，关联完整性由 Service 层校验。
--   4. 初始化数据只包含 4 条分类；管理员/农户/买家账号在阶段4生成。
-- ============================================================

CREATE DATABASE IF NOT EXISTS `farm_market`
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_general_ci;

USE `farm_market`;

SET NAMES utf8mb4;

-- 清理旧表；旧版本可能有外键，先临时关闭外键检查
SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS `order_log`;
DROP TABLE IF EXISTS `banner`;
DROP TABLE IF EXISTS `message`;
DROP TABLE IF EXISTS `order_item`;
DROP TABLE IF EXISTS `orders`;
DROP TABLE IF EXISTS `cart`;
DROP TABLE IF EXISTS `goods`;
DROP TABLE IF EXISTS `category`;
DROP TABLE IF EXISTS `address`;
DROP TABLE IF EXISTS `user`;
SET FOREIGN_KEY_CHECKS = 1;

-- ------------------------------------------------------------
-- 1. 用户表
-- 角色：farmer 农户、buyer 买家、admin 管理员
-- 状态：1 正常、0 封禁
-- ------------------------------------------------------------
CREATE TABLE `user` (
  `id` INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键id',
  `username` VARCHAR(50) NOT NULL UNIQUE COMMENT '账号',
  `password` VARCHAR(100) NOT NULL COMMENT 'BCrypt加密密码',
  `name` VARCHAR(50) DEFAULT NULL COMMENT '昵称',
  `phone` VARCHAR(11) DEFAULT NULL COMMENT '手机号',
  `role` VARCHAR(20) NOT NULL COMMENT '角色：farmer农户 / buyer买家 / admin管理员',
  `avatar` VARCHAR(255) DEFAULT NULL COMMENT '头像地址',
  `status` TINYINT DEFAULT 1 COMMENT '1正常 0封禁',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `last_login_time` DATETIME DEFAULT NULL COMMENT '最后登录时间',
  KEY `idx_role` (`role`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='用户表';

-- ------------------------------------------------------------
-- 2. 商品分类表
-- 分类删除前由 Service 校验分类下是否有商品，有则拒绝删除。
-- ------------------------------------------------------------
CREATE TABLE `category` (
  `id` INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键id',
  `category_name` VARCHAR(50) NOT NULL COMMENT '分类名称',
  `sort` INT DEFAULT 0 COMMENT '排序号，越小越靠前',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='商品分类表';

-- ------------------------------------------------------------
-- 3. 商品表
-- audit_status：0 待审核、1 审核通过、2 驳回
-- is_sale：1 上架、0 下架
-- is_delete：0 正常、1 逻辑删除
-- 买家可见条件：audit_status=1 AND is_sale=1 AND is_delete=0
-- ------------------------------------------------------------
CREATE TABLE `goods` (
  `id` INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键id',
  `category_id` INT NOT NULL COMMENT '分类id',
  `farmer_id` INT NOT NULL COMMENT '农户用户id',
  `goods_name` VARCHAR(100) NOT NULL COMMENT '商品名称',
  `price` DECIMAL(10,2) NOT NULL COMMENT '单价',
  `unit` VARCHAR(20) DEFAULT '份' COMMENT '计量单位：斤/公斤/箱/袋/份/个',
  `stock` INT NOT NULL DEFAULT 0 COMMENT '库存',
  `origin` VARCHAR(100) DEFAULT NULL COMMENT '产地',
  `plant_time` DATE DEFAULT NULL COMMENT '种植/采摘时间',
  `trace_info` VARCHAR(500) DEFAULT NULL COMMENT '溯源/检测信息',
  `intro` TEXT COMMENT '商品简介',
  `image_url` VARCHAR(255) DEFAULT NULL COMMENT '商品主图',
  `audit_status` TINYINT DEFAULT 0 COMMENT '0待审核 1审核通过 2驳回',
  `reject_reason` VARCHAR(200) DEFAULT NULL COMMENT '驳回理由',
  `audit_time` DATETIME DEFAULT NULL COMMENT '审核时间',
  `audit_user_id` INT DEFAULT NULL COMMENT '审核管理员id',
  `is_sale` TINYINT DEFAULT 1 COMMENT '1上架 0下架',
  `sales` INT DEFAULT 0 COMMENT '销量',
  `is_delete` TINYINT DEFAULT 0 COMMENT '逻辑删除 0正常 1已删除',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  KEY `idx_category` (`category_id`),
  KEY `idx_farmer` (`farmer_id`),
  KEY `idx_show` (`audit_status`, `is_sale`, `is_delete`),
  KEY `idx_sales` (`sales`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='商品表';

-- ------------------------------------------------------------
-- 4. 购物车表
-- 同一买家同一商品只允许一条记录，重复添加时累加数量。
-- 结算时前端传选中的 cartId 列表，不设计 selected 字段。
-- ------------------------------------------------------------
CREATE TABLE `cart` (
  `id` INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键id',
  `buyer_id` INT NOT NULL COMMENT '买家id',
  `goods_id` INT NOT NULL COMMENT '商品id',
  `num` INT NOT NULL DEFAULT 1 COMMENT '购买数量',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  UNIQUE KEY `uk_buyer_goods` (`buyer_id`, `goods_id`),
  KEY `idx_buyer` (`buyer_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='购物车表';

-- ------------------------------------------------------------
-- 5. 订单表
-- 一个订单只属于一个农户；买家一次结算跨多个农户时按 farmer_id 拆单。
-- order_status：0 待付款、1 待发货、2 已发货、3 已完成、4 已取消
-- 收货信息直接固化在订单中，不依赖地址表后续修改。
-- ------------------------------------------------------------
CREATE TABLE `orders` (
  `id` INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键id',
  `order_no` VARCHAR(32) NOT NULL UNIQUE COMMENT '订单编号',
  `buyer_id` INT NOT NULL COMMENT '买家id',
  `farmer_id` INT NOT NULL COMMENT '农户id',
  `total_price` DECIMAL(10,2) NOT NULL COMMENT '订单总价',
  `order_status` TINYINT DEFAULT 0 COMMENT '0待付款 1待发货 2已发货 3已完成 4已取消',
  `receiver_name` VARCHAR(50) NOT NULL COMMENT '收货人姓名',
  `receiver_phone` VARCHAR(11) NOT NULL COMMENT '收货人电话',
  `address` VARCHAR(200) NOT NULL COMMENT '收货地址',
  `remark` VARCHAR(200) DEFAULT NULL COMMENT '买家备注',
  `logistics_no` VARCHAR(50) DEFAULT NULL COMMENT '物流单号',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '下单时间',
  `pay_time` DATETIME DEFAULT NULL COMMENT '付款时间',
  `send_time` DATETIME DEFAULT NULL COMMENT '发货时间',
  `finish_time` DATETIME DEFAULT NULL COMMENT '完成时间',
  `cancel_time` DATETIME DEFAULT NULL COMMENT '取消时间',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  KEY `idx_buyer` (`buyer_id`),
  KEY `idx_farmer` (`farmer_id`),
  KEY `idx_status` (`order_status`),
  KEY `idx_create` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='订单表';

-- ------------------------------------------------------------
-- 6. 订单详情表
-- 保存下单时的商品名称、图片、产地和成交单价快照。
-- 商品后续改名、改价、删除，不影响历史订单展示。
-- ------------------------------------------------------------
CREATE TABLE `order_item` (
  `id` INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键id',
  `order_id` INT NOT NULL COMMENT '订单id',
  `goods_id` INT NOT NULL COMMENT '商品id',
  `farmer_id` INT NOT NULL COMMENT '农户id',
  `goods_name` VARCHAR(100) NOT NULL COMMENT '下单时商品名快照',
  `goods_image` VARCHAR(255) DEFAULT NULL COMMENT '下单时图片快照',
  `origin` VARCHAR(100) DEFAULT NULL COMMENT '下单时产地快照',
  `num` INT NOT NULL COMMENT '购买数量',
  `single_price` DECIMAL(10,2) NOT NULL COMMENT '下单时单价',
  `unit` VARCHAR(20) DEFAULT '份' COMMENT '下单时单位快照',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  KEY `idx_order` (`order_id`),
  KEY `idx_goods` (`goods_id`),
  KEY `idx_farmer` (`farmer_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='订单详情表';

-- ------------------------------------------------------------
-- 7. 留言表
-- 买家对商品留言，农户回复；管理员用 status=1 隐藏违规内容。
-- 商品详情页公开查询只显示 status=0 的留言。
-- ------------------------------------------------------------
CREATE TABLE `message` (
  `id` INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键id',
  `goods_id` INT NOT NULL COMMENT '商品id',
  `user_id` INT NOT NULL COMMENT '留言人id',
  `content` TEXT NOT NULL COMMENT '留言内容',
  `reply_content` TEXT COMMENT '农户回复内容',
  `reply_time` DATETIME DEFAULT NULL COMMENT '回复时间',
  `status` TINYINT DEFAULT 0 COMMENT '0正常 1隐藏',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '留言时间',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  KEY `idx_goods` (`goods_id`),
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='留言表';

-- ------------------------------------------------------------
-- 8. 收货地址表
-- 买家维护多个地址；阶段7 下单用 addressId，把地址内容复制到 orders 快照字段。
-- 同一买家最多一个默认地址由 Service 层保证，数据库不建唯一约束。
-- ------------------------------------------------------------
CREATE TABLE `address` (
  `id` INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键id',
  `user_id` INT NOT NULL COMMENT '用户id',
  `receiver_name` VARCHAR(50) NOT NULL COMMENT '收货人',
  `receiver_phone` VARCHAR(11) NOT NULL COMMENT '电话',
  `province` VARCHAR(50) DEFAULT NULL COMMENT '省',
  `city` VARCHAR(50) DEFAULT NULL COMMENT '市',
  `district` VARCHAR(50) DEFAULT NULL COMMENT '区/县',
  `detail` VARCHAR(200) NOT NULL COMMENT '详细地址',
  `is_default` TINYINT DEFAULT 0 COMMENT '1默认地址',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='收货地址表';

-- ------------------------------------------------------------
-- 9. 首页轮播图表
-- 管理员维护首页 banner；link_goods_id 可空，空表示不跳商品。
-- status：1 启用、0 禁用
-- ------------------------------------------------------------
CREATE TABLE `banner` (
  `id` INT PRIMARY KEY AUTO_INCREMENT COMMENT '主键id',
  `title` VARCHAR(100) DEFAULT NULL COMMENT '标题',
  `description` VARCHAR(255) DEFAULT NULL COMMENT '副标题/推荐文案',
  `image_url` VARCHAR(255) NOT NULL COMMENT '图片地址',
  `link_goods_id` INT DEFAULT NULL COMMENT '跳转商品id，可空',
  `sort` INT DEFAULT 0 COMMENT '排序，越小越靠前',
  `status` TINYINT DEFAULT 1 COMMENT '1启用 0禁用',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='首页轮播图表';

-- ------------------------------------------------------------
-- 10. 订单状态流转日志表
-- 订单每次状态变更由 Service 插入一条记录，记录操作人、前后状态和备注。
-- ------------------------------------------------------------
CREATE TABLE `order_log` (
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

-- ------------------------------------------------------------
-- 11. 订单售后申请表
-- 买家对已付款订单发起售后；当前为最小可用版本（申请与查询）。
-- ------------------------------------------------------------
CREATE TABLE `after_sale` (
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

-- ------------------------------------------------------------
-- 初始化数据：8 个基础分类
-- 管理员、农户、买家账号暂不插入，阶段4注册后再生成。
-- ------------------------------------------------------------
INSERT INTO `category` (`category_name`, `sort`) VALUES
  ('果蔬', 1),
  ('粮油', 2),
  ('畜禽', 3),
  ('干货', 4),
  ('水产', 5),
  ('茶叶', 6),
  ('花卉', 7),
  ('蜂蜜', 8);

-- ------------------------------------------------------------
-- 初始化结果自检
-- 预期：11 张表、8 条分类、0 个数据库外键
-- ------------------------------------------------------------
SELECT
  (SELECT COUNT(*) FROM information_schema.tables
    WHERE table_schema = 'farm_market'
      AND table_name IN ('user', 'category', 'goods', 'cart', 'orders', 'order_item', 'message', 'address', 'banner', 'order_log', 'after_sale')
      AND table_type = 'BASE TABLE') AS table_count,
  (SELECT COUNT(*) FROM `category`) AS category_count,
  (SELECT COUNT(*) FROM information_schema.table_constraints
    WHERE constraint_schema = 'farm_market'
      AND constraint_type = 'FOREIGN KEY') AS foreign_key_count;
