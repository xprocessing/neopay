-- =====================================================
-- NeoPay 开源付费中台 数据库初始化脚本
-- 数据库名：neopay
-- 字符集：utf8mb4
-- 存储引擎：InnoDB
-- =====================================================

-- 创建数据库（如不存在）
CREATE DATABASE IF NOT EXISTS `neopay` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

USE `neopay`;

-- =====================================================
-- 1. 管理员表 neopay_admin
-- =====================================================
CREATE TABLE IF NOT EXISTS `neopay_admin` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `username` varchar(32) NOT NULL COMMENT '管理员账号',
  `password` varchar(100) NOT NULL COMMENT 'bcrypt加密密码',
  `last_login_ip` varchar(50) DEFAULT '' COMMENT '最后登录IP',
  `last_login_time` datetime DEFAULT NULL COMMENT '最后登录时间',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='管理员表';

-- 插入默认管理员账号（密码：admin123，需首次登录修改）
-- 密码 hash 对应 bcrypt hash of 'admin123'
INSERT INTO `neopay_admin` (`username`, `password`) VALUES
('admin', '$2b$12$EixZaYVK1fsbw1ZfbX3OXePaWxn96p36WQoeG6Lruj3vjPGga31lW')
ON DUPLICATE KEY UPDATE `username` = `username`;

-- =====================================================
-- 2. 接入产品表 neopay_product
-- =====================================================
CREATE TABLE IF NOT EXISTS `neopay_product` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `app_id` varchar(40) NOT NULL COMMENT '产品唯一标识',
  `app_key` varchar(64) NOT NULL COMMENT '产品接口密钥',
  `name` varchar(60) NOT NULL COMMENT '产品名称',
  `logo` varchar(255) DEFAULT '' COMMENT '产品logo地址',
  `status` tinyint DEFAULT 1 COMMENT '1启用 0禁用',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_app_id` (`app_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='接入产品表';

-- =====================================================
-- 3. 会员套餐表 neopay_plan
-- =====================================================
CREATE TABLE IF NOT EXISTS `neopay_plan` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `app_id` varchar(40) NOT NULL COMMENT '所属产品ID',
  `name` varchar(60) NOT NULL COMMENT '套餐名称',
  `price` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '套餐价格',
  `days` int NOT NULL DEFAULT 0 COMMENT '有效天数',
  `sort` int DEFAULT 0 COMMENT '排序权重',
  `status` tinyint DEFAULT 1 COMMENT '1启用 0禁用',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_app_id` (`app_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员套餐表';

-- =====================================================
-- 4. 支付订单表 neopay_order
-- =====================================================
CREATE TABLE IF NOT EXISTS `neopay_order` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `order_no` varchar(40) NOT NULL COMMENT '平台唯一订单号',
  `app_id` varchar(40) NOT NULL COMMENT '所属产品ID',
  `user_id` varchar(64) NOT NULL COMMENT '第三方用户唯一ID',
  `plan_id` int NOT NULL COMMENT '购买套餐ID',
  `amount` decimal(10,2) NOT NULL COMMENT '支付金额',
  `pay_type` varchar(20) NOT NULL DEFAULT '' COMMENT 'wechat/alipay',
  `pay_status` tinyint DEFAULT 0 COMMENT '0待支付 1已支付',
  `pay_time` datetime DEFAULT NULL COMMENT '支付完成时间',
  `trade_no` varchar(100) DEFAULT '' COMMENT '支付平台交易号',
  `return_url` varchar(255) DEFAULT '' COMMENT '支付成功跳转地址',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_app_user` (`app_id`,`user_id`),
  KEY `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付订单表';

-- =====================================================
-- 5. 用户会员权益表 neopay_user_vip
-- =====================================================
CREATE TABLE IF NOT EXISTS `neopay_user_vip` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `app_id` varchar(40) NOT NULL COMMENT '所属产品ID',
  `user_id` varchar(64) NOT NULL COMMENT '第三方用户唯一ID',
  `expire_time` datetime NOT NULL COMMENT '会员到期时间',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_app_user` (`app_id`,`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户会员权益表';

-- =====================================================
-- 6. 支付渠道加密配置表 neopay_pay_config
-- =====================================================
CREATE TABLE IF NOT EXISTS `neopay_pay_config` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `pay_code` varchar(30) NOT NULL COMMENT '支付渠道标识 wechat/alipay',
  `config` longtext NOT NULL COMMENT 'AES-256加密存储JSON配置，禁止明文',
  `status` tinyint DEFAULT 1 COMMENT '1启用 0禁用',
  `updated_at` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pay_code` (`pay_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付渠道加密配置表';

-- =====================================================
-- 7. 系统配置表 neopay_system
-- =====================================================
CREATE TABLE IF NOT EXISTS `neopay_system` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `config_key` varchar(50) NOT NULL COMMENT '配置键名',
  `config_value` longtext NOT NULL COMMENT '配置值',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_config_key` (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统配置表';

-- 插入默认系统配置
INSERT INTO `neopay_system` (`config_key`, `config_value`) VALUES
('site_name', 'NeoPay 付费中台'),
('site_copyright', '© 2026 NeoPay. All rights reserved.'),
('domain', 'pay.gongziyu.com'),
('log_retention_days', '30'),
('request_timeout', '10'),
('api_limit_num', '5')
ON DUPLICATE KEY UPDATE `config_value` = VALUES(`config_value`);

-- =====================================================
-- 8. 支付操作日志表 neopay_pay_log
-- =====================================================
CREATE TABLE IF NOT EXISTS `neopay_pay_log` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `order_no` varchar(40) DEFAULT '' COMMENT '订单号',
  `content` longtext NOT NULL COMMENT '日志内容',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_order_no` (`order_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付操作日志表';

-- =====================================================
-- 9. API 访问日志表 neopay_api_log
-- =====================================================
CREATE TABLE IF NOT EXISTS `neopay_api_log` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `app_id` varchar(40) DEFAULT '' COMMENT '请求产品ID',
  `api` varchar(100) NOT NULL COMMENT '请求接口地址',
  `ip` varchar(50) NOT NULL COMMENT '请求IP',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_app_id` (`app_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='API访问日志表';

-- =====================================================
-- 10. 后台操作审计日志表 neopay_admin_oper_log
-- =====================================================
CREATE TABLE IF NOT EXISTS `neopay_admin_oper_log` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `admin_username` varchar(32) NOT NULL COMMENT '操作管理员账号',
  `oper_ip` varchar(50) NOT NULL COMMENT '操作IP',
  `oper_type` varchar(20) NOT NULL COMMENT '新增/编辑/删除/修改',
  `oper_content` varchar(255) NOT NULL COMMENT '操作内容',
  `before_value` longtext DEFAULT '' COMMENT '操作前数据',
  `after_value` longtext DEFAULT '' COMMENT '操作后数据',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='后台操作审计日志表';

-- =====================================================
-- 初始化完成提示
-- =====================================================
SELECT 'NeoPay database initialized successfully!' AS result;
