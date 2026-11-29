-- ============================================================
-- 演示账号（本地/答辩环境）
--
-- 目标库：farm_market
-- 说明：
--   - 密码均为 123456，下面的 BCrypt 密文与本地演示库一致；
--   - 按 username 判重，可重复执行；
--   - 只用于本地开发与答辩，不要导入生产库。
-- ============================================================

USE `farm_market`;

INSERT INTO `user` (`username`, `password`, `name`, `phone`, `role`, `status`)
SELECT 'buyer001', '$2a$10$66jBe824gQ0EAHFa1z2mzubnIwMnKficlSf8MsPXHStJbHMupswC6', '张三', '13900139000', 'buyer', 1
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `user` WHERE `username` = 'buyer001');

INSERT INTO `user` (`username`, `password`, `name`, `phone`, `role`, `status`)
SELECT 'buyer10test', '$2a$10$66jBe824gQ0EAHFa1z2mzubnIwMnKficlSf8MsPXHStJbHMupswC6', '演示买家', NULL, 'buyer', 1
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `user` WHERE `username` = 'buyer10test');

INSERT INTO `user` (`username`, `password`, `name`, `phone`, `role`, `status`)
SELECT 'farmer001', '$2a$10$jEZuKIXRWgfOW0tVEvIpmOSxbNUW9JLGloQ8gak913BrwGDY21632', 'farmer001', '13800138002', 'farmer', 1
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `user` WHERE `username` = 'farmer001');

INSERT INTO `user` (`username`, `password`, `name`, `phone`, `role`, `status`)
SELECT 'farmer002', '$2a$10$vATTYGUMDFgcTnsDTXeHHunMMdSa1n2lCL0uLIDnXNPr2jeTj3vsm', 'farmer002', NULL, 'farmer', 1
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `user` WHERE `username` = 'farmer002');

INSERT INTO `user` (`username`, `password`, `name`, `phone`, `role`, `status`)
SELECT 'admin001', '$2a$10$he6cK4oww5UO79KtxqPOieZ/aytIA94qo2G7PI4Nj0pau4B6OjA9C', '平台管理员', '13800138000', 'admin', 1
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `user` WHERE `username` = 'admin001');

SELECT `id`, `username`, `name`, `role`, `status`
FROM `user`
ORDER BY `id`;
