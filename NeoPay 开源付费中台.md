# NeoPay 开源付费中台 安全加固终极完整版AI开发方案（100%可商用无偏差）

## 一、项目基础信息（固定不可修改）

- **项目名称**：NeoPay

- **官方域名**：pay\.gongziyu\.com

- **技术栈**：Java 17+ / Spring Boot 3.2+ / Spring Data JPA / MySQL 8.0 / Redis / Thymeleaf / Bootstrap 5 / Spring Task Scheduling

- **项目定位**：开源、通用、零代码快速接入多产品付费中台（商用安全加固终极版）

- **支持终端**：网站、桌面软件、APP、小程序

- **支付渠道**：微信支付V3、支付宝官方原生支付

- **开源协议**：MIT（完全免费商用、二次分发，附带版权约束）

- **核心目标**：多产品统一付费、统一会员、统一订单、统一后台，第三方产品5分钟极简接入，无需开发付费模块，**全程防攻击、防刷、防篡改**

- **运行模式**：单项目部署、自带后台、自带支付页面、对外API接口服务

- **安全等级**：商用级（防重放、防伪造、防SQL注入、防XSS、防CSRF、幂等防护、IP白名单、数据加密、操作审计）

## 二、整体架构设计（AI严格遵循）

### 2\.1 架构拓扑

第三方业务后端 → NeoPay API服务（签名\+防重放校验） → 业务逻辑层（幂等\+权限校验） → MySQL数据库（加密存储） → 微信/支付宝官方支付接口（IP白名单校验）

### 2\.2 分层结构

- **接入层**：对外开放REST API、**双重防重放中间件**、签名鉴权、跨域处理、请求日志、接口限流、安全响应头、统一错误码拦截

- **业务层**：产品管理、套餐管理、订单管理、会员管理、支付回调幂等处理、后台操作审计、定时日志清理任务

- **支付层**：封装微信V3、支付宝SDK，统一支付生成、严格回调验签、官方IP白名单校验、敏感配置动态解密

- **数据层**：Spring Data JPA ORM防注入、敏感数据AES\-256加密存储、数据库字段严格校验、索引优化

- **视图层**：后台管理页面（CSRF防护）、前端统一支付页面（XSS防护、防抖、轮询校验）

## 三、项目目录结构（AI严格创建，目录完全一致）

```Plain Text
neopay/
├── pom.xml                 # Maven依赖管理（Spring Boot 3.2）
├── .gitignore              # 忽略文件配置
├── LICENSE                 # MIT开源协议文件（商用约束完整版）
├── README.md               # 项目介绍、部署、安全接入文档、接口文档
├── install.sql             # 数据库初始化脚本
├── dev-log/                # 开发日志
├── src/main/java/com/neopay/
│   ├── NeoPayApplication.java  # Spring Boot主入口、@EnableScheduling
│   ├── config/                 # 全局配置（安全加固）
│   │   ├── SecurityConfig.java     # BCrypt加密、Spring Security关闭默认配置
│   │   ├── WebMvcConfig.java       # 拦截器注册（限流+后台认证）
│   │   ├── CorsConfig.java         # CORS跨域配置
│   │   ├── RedisConfig.java        # Redis连接配置
│   │   └── SecurityHeaderFilter.java # 全局安全响应头（HSTS/CSP/XSS）
│   ├── entity/                # JPA实体类（共10个）
│   │   ├── Admin.java
│   │   ├── Product.java
│   │   ├── Plan.java
│   │   ├── Order.java
│   │   ├── UserVip.java
│   │   ├── PayConfig.java
│   │   ├── SystemConfig.java
│   │   ├── PayLog.java
│   │   ├── ApiLog.java
│   │   └── AdminOperLog.java
│   ├── repository/            # Spring Data JPA Repository层
│   │   ├── AdminRepository.java
│   │   ├── ProductRepository.java
│   │   ├── PlanRepository.java
│   │   ├── OrderRepository.java
│   │   ├── UserVipRepository.java
│   │   ├── PayConfigRepository.java
│   │   ├── SystemConfigRepository.java
│   │   ├── PayLogRepository.java
│   │   ├── ApiLogRepository.java
│   │   └── AdminOperLogRepository.java
│   ├── controller/
│   │   ├── api/               # 对外开放API REST控制器
│   │   │   ├── PlanController.java   # GET /api/plan/list
│   │   │   ├── UserController.java   # POST /api/user/check, /api/user/info
│   │   │   ├── OrderController.java  # POST /api/order/create, /api/order/query
│   │   │   └── NotifyController.java # POST /api/pay/notify/wechat, /api/pay/notify/alipay
│   │   ├── admin/             # 后台管理控制器
│   │   │   ├── LoginController.java
│   │   │   ├── DashboardController.java
│   │   │   ├── ProductAdminController.java
│   │   │   ├── PlanAdminController.java
│   │   │   ├── OrderAdminController.java
│   │   │   ├── VipAdminController.java
│   │   │   ├── PayConfigAdminController.java
│   │   │   └── SystemAdminController.java
│   │   └── PayPageController.java  # 统一支付页面控制器
│   ├── service/               # 业务逻辑层（@Service）
│   │   ├── OrderService.java  # 订单创建/支付回调幂等
│   │   ├── VipService.java    # 会员查询/续费/叠加
│   │   ├── StatService.java   # 后台统计数据
│   │   ├── LogService.java    # 审计日志/支付日志/API日志
│   │   └── ProductService.java # 产品CRUD
│   ├── security/              # 安全核心组件
│   │   ├── RateLimitInterceptor.java    # 接口限流（单IP每秒5次）
│   │   ├── AdminAuthInterceptor.java    # 后台登录认证拦截
│   │   └── LoginRateLimitService.java   # 登录限流（5次锁定10分钟）
│   ├── pay/                   # 支付核心封装
│   │   ├── WechatPayService.java  # 微信V3支付（IP白名单+幂等）
│   │   └── AlipayService.java     # 支付宝支付（IP白名单+幂等）
│   ├── util/                  # 核心工具类
│   │   ├── SignUtil.java          # MD5签名算法（nonce+时间戳校验）
│   │   ├── ApiSignValidator.java  # API签名验证服务（@Component）
│   │   ├── ResponseUtil.java      # 统一返回格式、错误码封装
│   │   ├── AesUtil.java           # AES-256加密解密工具
│   │   ├── CsrfUtil.java          # CSRF Token工具
│   │   ├── IpUtil.java            # 客户端真实IP提取
│   │   └── CommonUtil.java        # 订单号/AppID生成、随机字符串
│   └── scheduler/             # 定时任务
│       └── LogCleanupTask.java    # 每日凌晨2点自动清理过期日志
└── src/main/resources/
    ├── application.yml         # Spring Boot全局配置（数据库/Redis/域名/密钥）
    ├── templates/              # Thymeleaf前端页面模板
    │   ├── admin/              # 后台管理页面（共9个）
    │   │   ├── login.html
    │   │   ├── dashboard.html
    │   │   ├── product_list.html
    │   │   ├── product_edit.html
    │   │   ├── plan_list.html
    │   │   ├── plan_edit.html
    │   │   ├── order_list.html
    │   │   ├── vip_list.html
    │   │   ├── pay_config.html
    │   │   └── system_setting.html
    │   └── pay.html            # 统一支付页面（XSS防护、防抖、轮询）
    └── static/                 # 静态资源（CSS/JS/图片，可扩展）
```

## 四、数据库设计（安全加固终极完整版）

数据库名：**neopay**，表前缀：**neopay\_**，编码utf8mb4，引擎InnoDB，所有敏感字段加密存储，新增审计日志、定时任务配套设计

### 4\.1 管理员表 neopay\_admin

```Plain Text
CREATE TABLE `neopay_admin` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `username` varchar(32) NOT NULL COMMENT '管理员账号',
  `password` varchar(100) NOT NULL COMMENT 'bcrypt加密密码',
  `last_login_ip` varchar(50) DEFAULT '' COMMENT '最后登录IP',
  `last_login_time` datetime DEFAULT NULL COMMENT '最后登录时间',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='管理员表';
```

### 4\.2 产品表 neopay\_product

```Plain Text
CREATE TABLE `neopay_product` (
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
```

### 4\.3 会员套餐表 neopay\_plan

```Plain Text
CREATE TABLE `neopay_plan` (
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
```

### 4\.4 订单表 neopay\_order

```Plain Text
CREATE TABLE `neopay_order` (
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
```

### 4\.5 用户会员表 neopay\_user\_vip

```Plain Text
CREATE TABLE `neopay_user_vip` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `app_id` varchar(40) NOT NULL COMMENT '所属产品ID',
  `user_id` varchar(64) NOT NULL COMMENT '第三方用户唯一ID',
  `expire_time` datetime NOT NULL COMMENT '会员到期时间',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_app_user` (`app_id`,`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户会员权益表';
```

### 4\.6 支付配置表 neopay\_pay\_config（安全加固终极版）

```Plain Text
CREATE TABLE `neopay_pay_config` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `pay_code` varchar(30) NOT NULL COMMENT '支付渠道标识 wechat/alipay',
  `config` longtext NOT NULL COMMENT 'AES-256加密存储JSON配置，禁止明文',
  `status` tinyint DEFAULT 1 COMMENT '1启用 0禁用',
  `updated_at` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pay_code` (`pay_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付渠道加密配置表';
```

### 4\.7 系统配置表 neopay\_system（完整键名定义）

```Plain Text
CREATE TABLE `neopay_system` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `config_key` varchar(50) NOT NULL COMMENT '配置键名',
  `config_value` longtext NOT NULL COMMENT '配置值',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_config_key` (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统配置表';
```

**系统配置固定键名清单（强制实现）**

- `site\_name`：网站后台名称

- `site\_copyright`：底部版权信息

- `domain`：项目主域名

- `log\_retention\_days`：日志保留天数（默认30）

- `request\_timeout`：接口请求超时时间（默认10秒）

- `api\_limit\_num`：接口每秒限流次数（默认5）

### 4\.8 支付日志表 neopay\_pay\_log

```Plain Text
CREATE TABLE `neopay_pay_log` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `order_no` varchar(40) DEFAULT '' COMMENT '订单号',
  `content` longtext NOT NULL COMMENT '日志内容',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_order_no` (`order_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付操作日志表';
```

### 4\.9 API访问日志表 neopay\_api\_log

```Plain Text
CREATE TABLE `neopay_api_log` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `app_id` varchar(40) DEFAULT '' COMMENT '请求产品ID',
  `api` varchar(100) NOT NULL COMMENT '请求接口地址',
  `ip` varchar(50) NOT NULL COMMENT '请求IP',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_app_id` (`app_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='API访问日志表';
```

### 4\.10 后台操作审计日志表 neopay\_admin\_oper\_log（安全必备）

```Plain Text
CREATE TABLE `neopay_admin_oper_log` (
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
```

## 五、核心配置加密规范（补齐缺失细节）

### 5\.1 支付配置加密JSON结构（AES\-256入库）

所有支付渠道配置以JSON格式组装后AES\-256加密存入 `neopay\_pay\_config\.config` 字段，禁止明文存储

**微信V3支付配置结构**

```Plain Text
{
  "mchid": "微信商户号",
  "api_v3_key": "微信V3密钥",
  "private_key": "微信商户私钥完整内容",
  "cert_serial_no": "商户证书序列号",
  "notify_url": "https://pay.gongziyu.com/api/pay/notify/wechat"
}
```

**支付宝支付配置结构**

```Plain Text
{
  "app_id": "支付宝应用APPID",
  "private_key": "支付宝应用私钥",
  "alipay_public_key": "支付宝平台公钥",
  "notify_url": "https://pay.gongziyu.com/api/pay/notify/alipay",
  "return_url": ""
}
```

## 六、全局统一错误码定义（完全固化，AI强制遵循）

全局所有接口统一使用以下错误码，禁止自定义新增，覆盖所有业务场景

|错误码code|含义说明|
|---|---|
|0|请求成功|
|1001|签名校验失败|
|1002|请求时间戳过期（超出±30秒误差）|
|1003|nonce随机数重复，防重放拦截|
|1004|产品不存在或已被禁用|
|2001|订单不存在|
|2002|订单已支付，禁止重复操作|
|3001|请求参数校验失败、参数非法|
|4001|支付回调官方签名验签失败|
|4002|非官方支付回调IP，拦截请求|
|5000|服务器内部异常|
|6001|支付渠道未配置或已禁用|

## 七、核心通用安全规则（AI强制100%实现，不可修改）

### 7\.1 安全API签名\+防重放机制（高危漏洞修复）

**新增强制公共参数**：所有对外开放接口必须携带 `app\_id、timestamp、nonce、sign` 四个参数，缺一直接拦截

**参数规范**：

- timestamp：秒级时间戳，允许误差±30秒，超时拦截

- nonce：32位随机字符串，单次请求唯一，不可重复使用

- 服务端Redis缓存已使用 nonce\+timestamp，30秒过期，彻底防重放

**签名生成逻辑（最终安全版）**：

1. 剔除空值参数、剔除sign参数

2. 参数按键名ASCII升序排序

3. 拼接为 `key1=value1\&amp;key2=value2` 标准格式

4. 尾部拼接 `\&amp;app\_key=xxx`

5. MD5加密后转大写，生成最终sign

### 7\.2 支付回调幂等性规则（高危漏洞修复）

- 所有支付回调请求，优先根据 order\_no 查询订单状态

- 若订单状态为**已支付**，直接返回成功，不重复执行业务、不叠加会员时长

- 仅待支付订单允许执行回调逻辑，全局唯一幂等

- 新增微信、支付宝官方回调IP白名单，非官方IP直接拦截拒绝

### 7\.3 数据安全规则

- 支付密钥、商户ID、私钥等敏感配置**AES\-256加密入库**，代码运行时动态解密，全程无明文存储

- 管理员密码强制bcrypt加盐加密，禁止明文、弱密码（≥8位字母\+数字组合）

- 所有用户可控参数强制类型校验、长度过滤、特殊字符转义，杜绝SQL注入、XSS攻击

### 7\.4 后台安全规则

- 所有后台操作页面、接口启用**CSRF Token防护**

- 后台登录限流：单IP5次密码错误，锁定10分钟

- 全局接口限流：单IP每秒最大5次请求，防止刷库、暴力破解

- 所有敏感操作（改会员、改配置、删订单）强制记录审计日志，可追溯

### 7\.5 统一API返回格式

```Plain Text
{
    "code": 0, // 0成功 非0失败
    "msg": "提示信息",
    "data": {} // 业务数据
}
```

### 7\.6 订单号生成规则

时间戳\(14位\) \+ 随机6位数字，全局唯一，不可重复

### 7\.7 会员续费规则

- 用户无会员：到期时间 = 当前时间 \+ 套餐天数

- 用户已有会员：到期时间 = 原到期时间 \+ 套餐天数（叠加续费）

### 7\.8 定时日志清理规则（补齐缺失逻辑）

- 技术实现：基于`@Scheduled`注解 + Spring Task Scheduling 实现常驻定时任务

- 执行周期：每日凌晨2点自动执行

- 清理规则：自动删除创建时间超过系统配置 `log\_retention\_days`（默认30天）的支付日志、API访问日志

- 保留规则：后台审计日志永久保留，不自动清理

## 八、对外开放API 完整请求/响应详情（100%固化无偏差）

基础域名：`https://pay\.gongziyu\.com/api`，所有接口强制携带公共参数：app\_id、timestamp、nonce、sign

### 8\.1 GET /api/plan/list 获取产品套餐列表

**请求参数**：公共参数无额外参数

**响应示例**

```Plain Text
{
  "code": 0,
  "msg": "success",
  "data": [
    {
      "id": 1,
      "app_id": "prod_xxxxxx",
      "name": "月度会员",
      "price": 9.90,
      "days": 30,
      "sort": 1,
      "status": 1
    }
  ]
}
```

### 8\.2 POST /api/user/check 校验用户会员状态

**请求参数**：user\_id（第三方用户唯一ID，必填）

**响应示例**

```Plain Text
{
  "code": 0,
  "msg": "success",
  "data": {
    "is_vip": true,
    "expire_time": "2026-12-31 23:59:59"
  }
}
```

### 8\.3 POST /api/user/info 获取用户会员详情

**请求参数**：user\_id（第三方用户唯一ID，必填）

**响应示例**

```Plain Text
{
  "code": 0,
  "msg": "success",
  "data": {
    "is_vip": true,
    "expire_time": "2026-12-31 23:59:59",
    "create_time": "2025-01-01 10:00:00",
    "remaining_days": 245
  }
}
```

### 8\.4 POST /api/order/create 创建支付订单

**请求参数**：user\_id、plan\_id、pay\_type（alipay/wechat）、return\_url（选填，支付成功跳转地址）

**响应示例**

```Plain Text
{
  "code": 0,
  "msg": "success",
  "data": {
    "order_no": "20260428120000123456",
    "pay_url": "https://pay.gongziyu.com/pay/20260428120000123456",
    "amount": 9.90,
    "plan_name": "月度会员"
  }
}
```

### 8\.5 POST /api/order/query 查询订单状态

**请求参数**：order\_no（订单号，必填）

**响应示例**

```Plain Text
{
  "code": 0,
  "msg": "success",
  "data": {
    "order_no": "20260428120000123456",
    "pay_status": 1,
    "amount": 9.90,
    "pay_type": "alipay",
    "trade_no": "2026042822001404981412345678",
    "pay_time": "2026-04-28 12:01:30"
  }
}
```

### 8\.6 POST /api/pay/notify/wechat 微信支付回调

### 8\.7 POST /api/pay/notify/alipay 支付宝支付回调

回调接口严格执行：IP白名单校验、官方签名验签、订单幂等判断，无固定JSON响应，遵循支付官方协议返回对应文本结果

## 九、后台管理页面 字段与表单完整定义（补齐所有缺失）

### 9\.1 产品管理页面

**列表展示字段**：ID、app\_id、产品名称、logo、状态、创建时间、操作（编辑、启用/禁用）

**新增/编辑表单字段**：

- 产品名称（必填）

- 产品logo地址（选填）

- 启用状态（开关选择）

- 自动生成app\_id、app\_key（后台自动生成，前端不可编辑）

**操作日志**：新增、编辑、状态切换均记录审计日志，保存操作前后数据

### 9\.2 套餐管理页面

**列表展示字段**：ID、所属产品、套餐名称、价格、有效天数、排序、状态、创建时间、操作

**新增/编辑表单字段**：

- 所属产品（下拉选择已启用产品）

- 套餐名称（必填）

- 套餐价格（必填，保留2位小数）

- 有效天数（必填，正整数）

- 排序权重（数字，越大越靠前）

- 启用状态（开关）

### 9\.3 订单管理页面

**列表展示字段**：订单号、所属产品、用户ID、套餐名称、支付金额、支付方式、支付状态、创建时间、支付时间、交易号、操作

**搜索条件**：订单号、用户ID、产品筛选、支付状态、时间范围

**功能**：详情查看、手动补单、数据导出、分页

### 9\.4 会员管理页面

**列表展示字段**：ID、产品ID、用户ID、会员到期时间、创建时间、操作

**功能操作**：手动续费（叠加天数）、手动修改到期时间、查看详情

**搜索条件**：用户ID、产品ID

### 9\.5 支付配置页面

分微信V3、支付宝两个配置卡片，所有配置提交后自动AES\-256加密入库，禁止明文存储

支持开关单独开启/关闭对应支付渠道，修改操作强制记录审计日志

### 9\.6 系统设置页面

可配置字段：网站名称、版权信息、主域名、日志保留天数、接口限流次数

## 十、支付页面交互细节（完全固化）

- 页面自适应电脑、手机端，基于Bootstrap5响应式布局

- 展示信息：产品名称、套餐名称、支付金额、支付倒计时

- 支付方式：微信扫码、支付宝扫码双选项

- 防重复提交：点击支付后按钮防抖锁定，3秒内不可重复点击

- 订单状态校验：前端**每3秒轮询一次订单状态**，无需WebSocket，稳定可靠

- 支付成功逻辑：弹窗提示成功，自动跳转订单创建时传入的return\_url，无则返回首页

- 安全防护：全局参数XSS转义、非法参数拦截、超时订单自动失效提示

## 十一、核心业务流程（安全闭环版）

### 11\.1 产品接入流程

1. 后台新增产品，系统自动生成唯一app\_id、app\_key，自动记录操作日志

2. 后台为该产品配置对应会员套餐

3. 第三方**业务后端**携带完整签名参数调用API完成接入（禁止前端直接调用）

### 11\.2 用户支付开通会员安全流程

1. 用户在第三方产品点击开通会员

2. **第三方后端**生成nonce、timestamp、签名，调用 `/api/order/create` 创建订单（可携带return\_url）

3. NeoPay服务端校验：产品状态、签名、时间戳、nonce防重放

4. 校验通过生成订单，返回统一支付页链接 `pay\.gongziyu\.com/pay/订单号`

5. 前端跳转至支付页，用户选择微信/支付宝付款

6. 支付成功后，官方回调对应notify接口，服务端校验**回调IP\+官方签名**

7. 执行**订单幂等判断**，未支付订单更新状态、叠加会员时长

8. 第三方后端轮询查询订单状态，支付成功后解锁付费功能

## 十二、页面功能安全规范

### 12\.1 统一支付页面 pay\.html

- 自适应电脑/手机端

- 展示产品名称、套餐名称、支付金额

- 展示微信、支付宝两种支付方式

- 支付中禁止重复提交、防抖拦截

- 全局XSS过滤、参数转义

- 支付成功提示并安全跳转回原产品

### 12\.2 后台管理页面

- 基于Bootstrap5开发，简洁清爽后台风格

- 所有列表支持分页、搜索、筛选，参数过滤防注入

- 所有敏感操作二次确认

- 所有数据操作自动记录审计日志，全程可追溯

- 页面自带CSRF Token，禁止跨站请求

## 十三、全局安全加固清单（AI必做）

1. 移除所有前端AppKey明文代码，**强制后端中转调用所有付费接口**

2. 新增nonce随机数\+timestamp双重防重放机制，Redis缓存拦截重复请求

3. 支付回调全局幂等校验，杜绝重复加会员、重复到账漏洞

4. 支付敏感配置AES\-256加密入库，无明文存储

5. 后台全局CSRF防护、登录IP限流、接口频率限制

6. 新增后台操作审计日志，所有敏感操作可追溯

7. 支付回调官方IP白名单，拦截伪造回调请求

8. 全局配置Web安全响应头（HSTS、CSP、X\-XSS\-Protection）

9. 所有接口实时校验产品启用状态，禁用产品直接拦截

10. 基于`@Scheduled`注解 + Spring Task Scheduling 实现每日定时日志清理，自动保留30天日志

11. 管理员密码强校验规则（≥8位，字母\+数字组合）

12. 所有接入代码增加参数校验、异常捕获、容错处理

13. 全局统一错误码拦截，标准化异常返回

## 十四、部署与初始化规范

- 项目支持一键初始化，执行install\.sql自动创建所有数据表（含审计日志表）

- 默认生成初始管理员账号，后台强制首次登录修改密码

- 启动命令：`mvn spring-boot:run` 或 `java -jar target/neopay.jar`

- 启动前必配环境变量：
  - `NEOPAY_AES_KEY`：32位AES-256加密密钥，禁止使用默认值上线
  - `MYSQL_PASSWORD`：MySQL数据库密码
  - `REDIS_PASSWORD`：Redis密码
  - `NEOPAY_DOMAIN`：项目部署域名
  - `NEOPAY_JWT_SECRET`：JWT密钥

- 强制HTTPS部署，适配支付官方回调要求，开启HSTS强制加密

- 部署时配置独立AES加密密钥，密钥存放环境变量，禁止默认密钥上线、禁止密钥入库

- 启动自动加载定时日志清理任务，常驻后台运行

## 十五、依赖清单（完整版）

```Plain Text
Spring Boot 3.2.0
Spring Data JPA
Spring Security
Spring Data Redis (Lettuce)
Thymeleaf
MySQL Connector J
JJWT 0.12.3
FastJSON 2.0.40
Lombok
HikariCP
Apache HttpComponents 5
Jackson
Jakarta Validation
```

详细依赖参见 pom.xml 文件。

## 十六、开源合规说明（商用约束）

本项目基于**MIT开源协议**，允许免费商用、二次开发、二次分发，同时约束：

- 开源分发版本禁止移除项目原始版权声明

- 二次商用打包可自定义品牌，无需付费

- 禁止用于违法违规付费场景，开发者不承担违规连带责任

## 十七、安全合规版 多语言接入示例（Java/Python/PHP/JS）

**核心安全规则**：所有**app\_key 仅后端存储**，前端/小程序禁止保存、传输密钥；所有请求携带 nonce 随机数，杜绝重放攻击；所有代码增加参数校验、异常捕获。

### 17\.1 Java 后端安全接入示例（推荐 - 与本项目技术栈一致）

```java
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;

public class NeoPayClient {

    // 产品配置（仅后端存储，绝对不暴露前端）
    private static final String APP_ID = "你的产品app_id";
    private static final String APP_KEY = "你的产品app_key";
    private static final String API_URL = "https://pay.gongziyu.com/api";

    private static final HttpClient httpClient = HttpClient.newHttpClient();
    private static final Random random = new Random();

    // 生成32位随机nonce
    private static String generateNonce() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder sb = new StringBuilder(32);
        for (int i = 0; i < 32; i++) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        return sb.toString();
    }

    // 安全签名算法（防重放版）- 与NeoPay服务端完全一致
    private static String sign(Map<String, String> params) {
        // 参数过滤：剔除空值和sign参数
        Map<String, String> filtered = new TreeMap<>();
        for (Map.Entry<String, String> entry : params.entrySet()) {
            String value = entry.getValue();
            if (value != null && !value.isEmpty() && !"sign".equals(entry.getKey())) {
                filtered.put(entry.getKey(), value);
            }
        }
        // TreeMap已按键名ASCII升序排序
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : filtered.entrySet()) {
            sb.append(entry.getKey()).append("=").append(entry.getValue()).append("&");
        }
        sb.append("app_key=").append(APP_KEY);
        return md5Upper(sb.toString());
    }

    private static String md5Upper(String str) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(str.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02X", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("MD5 not available", e);
        }
    }

    // 发送GET请求
    private static String doGet(String path, Map<String, String> params) throws Exception {
        params.put("app_id", APP_ID);
        params.put("timestamp", String.valueOf(System.currentTimeMillis() / 1000));
        params.put("nonce", generateNonce());
        params.put("sign", sign(params));

        StringBuilder url = new StringBuilder(API_URL + path);
        if (!params.isEmpty()) {
            url.append("?");
            for (Map.Entry<String, String> entry : params.entrySet()) {
                url.append(entry.getKey()).append("=")
                   .append(URLEncoder.encode(entry.getValue(), "UTF-8")).append("&");
            }
            url.deleteCharAt(url.length() - 1);
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url.toString()))
                .timeout(Duration.ofSeconds(10))
                .GET().build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        return response.body();
    }

    // 发送POST请求
    private static String doPost(String path, Map<String, String> params) throws Exception {
        params.put("app_id", APP_ID);
        params.put("timestamp", String.valueOf(System.currentTimeMillis() / 1000));
        params.put("nonce", generateNonce());
        params.put("sign", sign(params));

        StringBuilder formBody = new StringBuilder();
        for (Map.Entry<String, String> entry : params.entrySet()) {
            formBody.append(entry.getKey()).append("=")
                    .append(URLEncoder.encode(entry.getValue(), "UTF-8")).append("&");
        }
        formBody.deleteCharAt(formBody.length() - 1);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(API_URL + path))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(formBody.toString()))
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        return response.body();
    }

    // 1. 获取套餐列表
    public static String getPlanList() {
        try {
            return doGet("/plan/list", new HashMap<>());
        } catch (Exception e) {
            return "{\"code\":500,\"msg\":\"请求异常：" + e.getMessage() + "\",\"data\":{}}";
        }
    }

    // 2. 检查用户会员状态
    public static String checkVip(String userId) {
        try {
            if (userId == null || userId.isEmpty()) {
                return "{\"code\":400,\"msg\":\"用户ID不能为空\",\"data\":{}}";
            }
            Map<String, String> params = new HashMap<>();
            params.put("user_id", userId);
            return doPost("/user/check", params);
        } catch (Exception e) {
            return "{\"code\":500,\"msg\":\"请求异常：" + e.getMessage() + "\",\"data\":{}}";
        }
    }

    // 3. 获取用户会员详情
    public static String getUserInfo(String userId) {
        try {
            if (userId == null || userId.isEmpty()) {
                return "{\"code\":400,\"msg\":\"用户ID不能为空\",\"data\":{}}";
            }
            Map<String, String> params = new HashMap<>();
            params.put("user_id", userId);
            return doPost("/user/info", params);
        } catch (Exception e) {
            return "{\"code\":500,\"msg\":\"请求异常：" + e.getMessage() + "\",\"data\":{}}";
        }
    }

    // 4. 创建支付订单
    public static String createOrder(String userId, int planId, String payType, String returnUrl) {
        try {
            if (userId == null || userId.isEmpty() || planId <= 0
                    || (!"alipay".equals(payType) && !"wechat".equals(payType))) {
                return "{\"code\":400,\"msg\":\"参数非法\",\"data\":{}}";
            }
            Map<String, String> params = new HashMap<>();
            params.put("user_id", userId);
            params.put("plan_id", String.valueOf(planId));
            params.put("pay_type", payType);
            if (returnUrl != null && !returnUrl.isEmpty()) {
                params.put("return_url", returnUrl);
            }
            return doPost("/order/create", params);
        } catch (Exception e) {
            return "{\"code\":500,\"msg\":\"请求异常：" + e.getMessage() + "\",\"data\":{}}";
        }
    }

    // 5. 查询订单状态
    public static String queryOrder(String orderNo) {
        try {
            if (orderNo == null || orderNo.isEmpty()) {
                return "{\"code\":400,\"msg\":\"订单号不能为空\",\"data\":{}}";
            }
            Map<String, String> params = new HashMap<>();
            params.put("order_no", orderNo);
            return doPost("/order/query", params);
        } catch (Exception e) {
            return "{\"code\":500,\"msg\":\"请求异常：" + e.getMessage() + "\",\"data\":{}}";
        }
    }

    // 使用示例
    public static void main(String[] args) {
        // 获取套餐列表
        String plans = getPlanList();
        System.out.println("套餐列表: " + plans);

        // 检查用户会员
        String vipStatus = checkVip("user_12345");
        System.out.println("会员状态: " + vipStatus);

        // 创建订单
        String order = createOrder("user_12345", 1, "alipay", "https://example.com/success");
        System.out.println("创建订单: " + order);
    }
}
```
### 17.2 Python 后端安全接入示例


```python
import hashlib
import time
import random
import string
import requests

# 产品配置（仅后端存储，绝对不暴露前端）
APP_ID = "你的产品app_id"
APP_KEY = "你的产品app_key"
API_URL = "https://pay.gongziyu.com/api"

# 生成32位随机nonce
def get_nonce() -> str:
    return ''.join(random.sample(string.ascii_letters + string.digits, 32))

# 安全签名算法（防重放版）
def neopay_sign(params: dict) -> str:
    # 参数过滤
    params = {k: v for k, v in params.items() if v != "" and k != "sign"}
    # 升序排序
    sorted_params = sorted(params.items(), key=lambda x: x[0])
    sign_str = "&".join([f"{k}={v}" for k, v in sorted_params])
    sign_str = sign_str + f"&app_key={APP_KEY}"
    return hashlib.md5(sign_str.encode("utf-8")).hexdigest().upper()

# 1. 检查用户会员状态
def check_vip(user_id: str):
    try:
        # 参数校验
        if not user_id:
            return {"code": 400, "msg": "用户ID不能为空", "data": {}}
        params = {
            "app_id": APP_ID,
            "user_id": user_id,
            "timestamp": int(time.time()),
            "nonce": get_nonce()
        }
        params["sign"] = neopay_sign(params)
        res = requests.post(f"{API_URL}/user/check", data=params, timeout=10)
        return res.json()
    except Exception as e:
        return {"code": 500, "msg": f"请求异常：{str(e)}", "data": {}}

# 2. 获取套餐列表
def get_plan_list():
    try:
        params = {
            "app_id": APP_ID,
            "timestamp": int(time.time()),
            "nonce": get_nonce()
        }
        params["sign"] = neopay_sign(params)
        res = requests.get(f"{API_URL}/plan/list", params=params, timeout=10)
        return res.json()
    except Exception as e:
        return {"code": 500, "msg": f"请求异常：{str(e)}", "data": {}}

# 3. 创建支付订单（支持自定义跳转地址）
def create_order(user_id: str, plan_id: int, pay_type: str = "alipay", return_url: str = ""):
    try:
        if not user_id or not plan_id or pay_type not in ["alipay", "wechat"]:
            return {"code": 400, "msg": "参数非法", "data": {}}
        params = {
            "app_id": APP_ID,
            "user_id": user_id,
            "plan_id": plan_id,
            "pay_type": pay_type,
            "return_url": return_url,
            "timestamp": int(time.time()),
            "nonce": get_nonce()
        }
        params["sign"] = neopay_sign(params)
        res = requests.post(f"{API_URL}/order/create", data=params, timeout=10)
        return res.json()
    except Exception as e:
        return {"code": 500, "msg": f"请求异常：{str(e)}", "data": {}}

# 4. 查询订单状态
def query_order(order_no: str):
    try:
        if not order_no:
            return {"code": 400, "msg": "订单号不能为空", "data": {}}
        params = {
            "app_id": APP_ID,
            "order_no": order_no,
            "timestamp": int(time.time()),
            "nonce": get_nonce()
        }
        params["sign"] = neopay_sign(params)
        res = requests.post(f"{API_URL}/order/query", data=params, timeout=10)
        return res.json()
    except Exception as e:
        return {"code": 500, "msg": f"请求异常：{str(e)}", "data": {}}

```

### 17\.3 PHP 后端安全接入示例

```php
<?php
// 产品配置（仅后端私有，禁止前端输出）
define('NEOPAY_APP_ID', '你的产品app_id');
define('NEOPAY_APP_KEY', '你的产品app_key');
define('NEOPAY_API_URL', 'https://pay.gongziyu.com/api');

// 生成32位随机nonce
function get_nonce(){
    $chars = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789';
    return substr(str_shuffle($chars),0,32);
}

// 安全签名函数
function neopay_sign($params) {
    unset($params['sign']);
    // 过滤空参数
    $params = array_filter($params, function($val) {
        return $val !== '' && $val !== null;
    });
    ksort($params);
    $sign_str = http_build_query($params);
    $sign_str .= '&app_key=' . NEOPAY_APP_KEY;
    return strtoupper(md5($sign_str));
}

// 检查会员状态
function check_vip($user_id) {
    if(empty($user_id)) return ['code'=>400,'msg'=>'参数非法','data'=>[]];
    $params = [
        'app_id' => NEOPAY_APP_ID,
        'user_id' => $user_id,
        'timestamp' => time(),
        'nonce' => get_nonce()
    ];
    $params['sign'] = neop
```

> （注：文档部分内容可能由 AI 生成）
