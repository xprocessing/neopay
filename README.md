# NeoPay 开源付费中台 (Java Spring Boot 版)

## 项目简介

NeoPay 是一个开源、通用的零代码快速接入多产品付费中台，支持微信支付V3、支付宝官方原生支付。

## 技术栈

- **后端**: Java 17 / Spring Boot 3.2 / Spring Data JPA / Spring Security
- **数据库**: MySQL 8.0 / Redis
- **模板引擎**: Thymeleaf / Bootstrap 5
- **安全**: AES-256 / BCrypt / MD5签名 / CSRF / IP白名单 / 限流

## 快速启动

### 1. 环境要求
- JDK 17+
- MySQL 8.0+
- Redis 6.0+
- Maven 3.8+

### 2. 初始化数据库
```sql
source install.sql
```

### 3. 配置环境变量
```bash
export MYSQL_PASSWORD=your_mysql_password
export REDIS_PASSWORD=your_redis_password
export NEOPAY_AES_KEY=your_32_char_aes_key
export NEOPAY_JWT_SECRET=your_jwt_secret
```

### 4. 启动项目
```bash
mvn clean package -DskipTests
java -jar target/neopay.jar
```

浏览器访问: http://localhost:8000/admin/login

## API 接口

基础域名: `http://localhost:8000/api`

所有接口强制携带公共参数: `app_id、timestamp、nonce、sign`

### 套餐列表
- `GET /api/plan/list` - 获取产品套餐列表

### 用户会员
- `POST /api/user/check` - 校验用户会员状态
- `POST /api/user/info` - 获取用户会员详情

### 订单
- `POST /api/order/create` - 创建支付订单
- `POST /api/order/query` - 查询订单状态

### 支付回调
- `POST /api/pay/notify/wechat` - 微信支付回调
- `POST /api/pay/notify/alipay` - 支付宝支付回调

## 安全特性

1. API签名 + nonce/timestamp 双重防重放
2. 支付回调幂等性校验
3. 敏感配置 AES-256 加密入库
4. 管理员密码 BCrypt 加盐加密
5. 登录 IP 限流（5次错误锁定10分钟）
6. 接口频率限制（单IP每秒5次）
7. 官方回调 IP 白名单校验
8. 后台操作审计日志
9. 全局安全响应头（HSTS、CSP、XSS Protection）
10. 每日凌晨自动清理过期日志

## 默认管理员

- 账号: admin
- 密码: admin123 （首次登录后请修改）
