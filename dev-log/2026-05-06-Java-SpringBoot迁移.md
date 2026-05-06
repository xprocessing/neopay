# NeoPay Java Spring Boot 迁移开发日志
日期: 2026-05-06
改动内容: Python FastAPI -> Java Spring Boot 完整项目迁移

## 迁移概述
将 NeoPay 开源付费中台从 Python FastAPI 完整迁移到 Java Spring Boot。

## 技术栈变更
- **前**: Python 3.10+ / FastAPI / SQLAlchemy / Jinja2 / APScheduler
- **后**: Java 17 / Spring Boot 3.2 / Spring Data JPA / Thymeleaf / @Scheduled

## 新增文件清单

### 项目配置
- pom.xml - Maven 依赖管理
- application.yml - Spring Boot 项目配置
- .gitignore
- README.md

### 核心入口
- NeoPayApplication.java - Spring Boot 主入口

### 实体层 (10个)
- Admin.java / Product.java / Plan.java / Order.java / UserVip.java
- PayConfig.java / SystemConfig.java / PayLog.java / ApiLog.java / AdminOperLog.java

### 数据访问层 (10个 Repository)
- AdminRepository / ProductRepository / PlanRepository / OrderRepository
- UserVipRepository / PayConfigRepository / SystemConfigRepository
- PayLogRepository / ApiLogRepository / AdminOperLogRepository

### 服务层 (6个)
- VipService - 会员管理（续费、查状态、剩余天数）
- OrderService - 订单管理（创建、查询、支付回调幂等处理）
- LogService - 日志记录（API日志、支付日志、操作审计）
- ProductService - 产品管理
- StatService - 后台统计
- LogCleanupTask - 定时日志清理（每日凌晨2点）

### 安全核心 (7个)
- SignUtil - MD5签名算法、nonce/timestamp防重放
- ApiSignValidator - API请求签名验证组件
- AesUtil - AES-256加密解密工具
- CsrfUtil - CSRF Token 工具
- IpUtil - 客户端IP获取
- ResponseUtil - 统一返回格式（含所有错误码）
- CommonUtil - 订单号生成、app_id/app_key生成
- RateLimitInterceptor - 接口限流（单IP每秒5次）
- AdminAuthInterceptor - 后台登录认证拦截
- LoginRateLimitService - 登录限流（5次错误锁定10分钟）
- SecurityHeaderFilter - 全局安全响应头（HSTS/CSP/XSS等）
- WebMvcConfig - 拦截器注册

### 支付层 (2个)
- WechatPayService - 微信V3支付封装
- AlipayService - 支付宝支付封装

### API控制器 (4个)
- PlanController - GET /api/plan/list
- UserController - POST /api/user/check, POST /api/user/info
- OrderController - POST /api/order/create, POST /api/order/query
- NotifyController - POST /api/pay/notify/wechat, POST /api/pay/notify/alipay

### 后台管理控制器 (8个)
- LoginController - 登录/登出
- DashboardController - 控制台首页
- ProductAdminController - 产品CRUD
- PlanAdminController - 套餐CRUD
- OrderAdminController - 订单管理/补单
- VipAdminController - 会员管理/续费
- PayConfigAdminController - 支付配置（AES加密）
- SystemAdminController - 系统设置

### 支付页面控制器
- PayPageController - 统一支付页面 + 订单状态查询API

### 模板 (10个)
- admin/login.html - 登录页
- admin/dashboard.html - 控制台
- admin/product_list.html / admin/product_edit.html - 产品管理
- admin/plan_list.html / admin/plan_edit.html - 套餐管理
- admin/order_list.html - 订单管理
- admin/vip_list.html - 会员管理
- admin/pay_config.html - 支付配置
- admin/system_setting.html - 系统设置
- pay.html - 统一支付页面（含倒计时、防抖、轮询）
