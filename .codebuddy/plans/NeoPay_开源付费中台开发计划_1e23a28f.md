---
name: NeoPay 开源付费中台开发计划
overview: 按照开发方案文档，从零搭建 NeoPay 开源付费中台，包含项目结构、数据库、安全层、支付集成、API接口、后台管理、前端页面等完整功能。
design:
  architecture:
    framework: html
  styleKeywords:
    - Modern
    - Clean
    - Professional
    - Responsive
    - Bootstrap5
    - Dashboard
  fontSystem:
    fontFamily: Microsoft YaHei, Arial, sans-serif
    heading:
      size: 24px
      weight: 600
    subheading:
      size: 18px
      weight: 500
    body:
      size: 14px
      weight: 400
  colorSystem:
    primary:
      - "#2C3E50"
      - "#3498DB"
      - "#1ABC9C"
    background:
      - "#F5F7FA"
      - "#FFFFFF"
    text:
      - "#303133"
      - "#606266"
      - "#909399"
    functional:
      - "#67C23A"
      - "#E6A23C"
      - "#F56C6C"
      - "#909399"
todos:
  - id: project-init
    content: 创建项目基础结构：目录搭建、config.py配置、requirements.txt依赖、install.sql数据库脚本、.gitignore
    status: completed
  - id: core-modules
    content: 实现核心安全模块：sign签名算法、aes加密解密、csrf防护、response统一响应、middleware安全中间件、utils工具函数
    status: completed
    dependencies:
      - project-init
  - id: db-models
    content: 创建所有数据库模型：admin、product、plan、order、vip、pay_config、system、log、admin_oper_log共10个SQLAlchemy模型
    status: completed
    dependencies:
      - project-init
  - id: pay-module
    content: 实现支付层封装：wechat.py微信V3支付、alipay.py支付宝支付，含IP白名单校验和幂等处理
    status: completed
    dependencies:
      - core-modules
      - db-models
  - id: service-layer
    content: 实现业务逻辑层：order_service、vip_service、stat_service、log_service、scheduler_service
    status: completed
    dependencies:
      - db-models
      - pay-module
  - id: api-routes
    content: 实现对外开放API接口：plan.list、user.check、user.info、order.create、order.query、notify.wechat、notify.alipay
    status: completed
    dependencies:
      - service-layer
  - id: admin-routes
    content: 实现后台管理接口：login、dashboard、product、plan、order、vip、pay、system共8个模块
    status: completed
    dependencies:
      - service-layer
  - id: templates-pages
    content: 创建所有Jinja2模板页面：后台管理页面(9个)、统一支付页面pay.html、静态资源文件css/js/img
    status: completed
    dependencies:
      - admin-routes
      - api-routes
  - id: main-entry
    content: 完成main.py入口文件：路由注册、中间件挂载、定时任务启动、应用启动配置，写入dev-log开发日志
    status: completed
    dependencies:
      - admin-routes
      - templates-pages
---

## 产品概述

NeoPay 是一个开源、通用、零代码快速接入多产品付费中台系统。支持网站、桌面软件、APP、小程序等多终端接入，提供统一的付费、会员、订单管理功能。第三方产品可在5分钟内完成付费模块接入，无需自行开发。

## 核心功能

- **多产品统一管理**：支持多个产品同时接入，每个产品拥有独立的 app_id 和 app_key
- **会员套餐管理**：灵活的套餐配置，支持价格、有效期、排序等设置
- **统一支付接入**：封装微信支付V3和支付宝官方原生支付，提供统一支付页面
- **订单管理**：完整的订单生命周期管理，支持查询、补单、导出
- **会员权益管理**：自动计算会员有效期，支持叠加续费
- **安全加固**：防重放攻击、防伪造签名、防SQL注入、防XSS、防CSRF、幂等防护、IP白名单、数据AES-256加密、操作审计日志
- **后台管理**：基于Bootstrap5的管理后台，包含数据统计、产品管理、套餐管理、订单管理、会员管理、支付配置、系统设置
- **定时任务**：基于APScheduler的日志自动清理任务
- **对外开放API**：6个REST API接口，支持第三方后端安全接入

## 技术栈选型

- **后端框架**：FastAPI（支持异步、自动生成API文档、高性能）
- **ORM**：SQLAlchemy 2.0+（防SQL注入、支持异步操作）
- **数据库**：MySQL 8.0（主数据存储）、Redis（缓存、限流、nonce防重放）
- **模板引擎**：Jinja2（服务端渲染后台页面和支付页面）
- **前端框架**：Bootstrap5（响应式布局、后台管理UI）
- **支付SDK**：wechatpayv3（微信支付V3）、python-alipay-sdk（支付宝）
- **安全库**：bcrypt（密码加密）、pycryptodome（AES-256加密）
- **定时任务**：APScheduler（日志清理、定时任务）

## 实现方案

### 项目架构设计

采用分层架构，严格按照文档定义的目录结构组织代码：

**接入层**：对外开放REST API、双重防重放中间件、签名鉴权、跨域处理、请求日志、接口限流、安全响应头、统一错误码拦截

**业务层**：产品管理、套餐管理、订单管理、会员管理、支付回调幂等处理、后台操作审计、定时日志清理任务

**支付层**：封装微信V3、支付宝SDK，统一支付生成、严格回调验签、官方IP白名单校验、敏感配置动态解密

**数据层**：SQLAlchemy ORM防注入、敏感数据AES-256加密存储、数据库字段严格校验、索引优化

**视图层**：后台管理页面（CSRF防护）、前端统一支付页面（XSS防护、防抖、轮询校验）

### 数据库设计

创建10张表，严格遵循文档定义的字段和结构：

1. `neopay_admin` - 管理员表（id, username, password, last_login_ip, last_login_time, created_at）
2. `neopay_product` - 接入产品表（id, app_id, app_key, name, logo, status, created_at, updated_at）
3. `neopay_plan` - 会员套餐表（id, app_id, name, price, days, sort, status, created_at, updated_at）
4. `neopay_order` - 支付订单表（id, order_no, app_id, user_id, plan_id, amount, pay_type, pay_status, pay_time, trade_no, return_url, created_at, updated_at）
5. `neopay_user_vip` - 用户会员权益表（id, app_id, user_id, expire_time, created_at, updated_at）
6. `neopay_pay_config` - 支付渠道加密配置表（id, pay_code, config, status, updated_at）
7. `neopay_system` - 系统配置表（id, config_key, config_value）
8. `neopay_pay_log` - 支付操作日志表（id, order_no, content, created_at）
9. `neopay_api_log` - API访问日志表（id, app_id, api, ip, created_at）
10. `neopay_admin_oper_log` - 后台操作审计日志表（id, admin_username, oper_ip, oper_type, oper_content, before_value, after_value, created_at）

### 安全加固实现

#### API签名防重放机制

- 所有API必须携带 app_id、timestamp、nonce、sign 四个参数
- timestamp：秒级时间戳，允许误差±30秒，超时拦截
- nonce：32位随机字符串，Redis缓存已使用nonce+timestamp，30秒过期，彻底防重放
- 签名生成逻辑：

1. 剔除空值参数、剔除sign参数
2. 参数按键名ASCII升序排序
3. 拼接为 key1=value1&key2=value2 标准格式
4. 尾部拼接 &app_key=xxx
5. MD5加密后转大写，生成最终sign

#### 数据安全规则

- 支付密钥、商户ID、私钥等敏感配置AES-256加密入库，代码运行时动态解密
- 管理员密码强制bcrypt加盐加密，禁止明文、弱密码（≥8位字母+数字组合）
- 所有用户可控参数强制类型校验、长度过滤、特殊字符转义

#### 支付回调幂等性规则

- 所有支付回调请求，优先根据 order_no 查询订单状态
- 若订单状态为已支付，直接返回成功，不重复执行业务、不叠加会员时长
- 仅待支付订单允许执行回调逻辑，全局唯一幂等
- 新增微信、支付宝官方回调IP白名单，非官方IP直接拦截拒绝

#### 后台安全规则

- 所有后台操作页面、接口启用CSRF Token防护
- 后台登录限流：单IP5次密码错误，锁定10分钟
- 全局接口限流：单IP每秒最大5次请求
- 所有敏感操作强制记录审计日志

### 统一API返回格式

```
{
    "code": 0,
    "msg": "提示信息",
    "data": {}
}
```

### 全局统一错误码

| 错误码 | 含义说明 |
| --- | --- |
| 0 | 请求成功 |
| 1001 | 签名校验失败 |
| 1002 | 请求时间戳过期 |
| 1003 | nonce随机数重复 |
| 1004 | 产品不存在或已被禁用 |
| 2001 | 订单不存在 |
| 2002 | 订单已支付 |
| 3001 | 请求参数校验失败 |
| 4001 | 支付回调官方签名验签失败 |
| 4002 | 非官方支付回调IP |
| 5000 | 服务器内部异常 |
| 6001 | 支付渠道未配置或已禁用 |


### API接口设计

对外开放6个API接口，基础路径：https://pay.gongziyu.com/api

1. **GET /api/plan/list** - 获取产品套餐列表

- 请求参数：公共参数（app_id、timestamp、nonce、sign）
- 返回：套餐列表（id, app_id, name, price, days, sort, status）

2. **POST /api/user/check** - 校验用户会员状态

- 请求参数：user_id（必填）
- 返回：is_vip（布尔值）、expire_time

3. **POST /api/user/info** - 获取用户会员详情

- 请求参数：user_id（必填）
- 返回：is_vip、expire_time、create_time、remaining_days

4. **POST /api/order/create** - 创建支付订单

- 请求参数：user_id、plan_id、pay_type、return_url（选填）
- 返回：order_no、pay_url、amount、plan_name

5. **POST /api/order/query** - 查询订单状态

- 请求参数：order_no（必填）
- 返回：order_no、pay_status、amount、pay_type、trade_no、pay_time

6. **POST /api/pay/notify/wechat** - 微信支付回调

- 执行：IP白名单校验、官方签名验签、订单幂等判断

7. **POST /api/pay/notify/alipay** - 支付宝支付回调

- 执行：IP白名单校验、官方签名验签、订单幂等判断

### 定时任务设计

使用APScheduler实现：

- 执行周期：每日凌晨2点自动执行
- 清理规则：自动删除创建时间超过系统配置 log_retention_days（默认30天）的支付日志、API访问日志
- 保留规则：后台审计日志永久保留，不自动清理

### 订单号生成规则

时间戳(14位) + 随机6位数字，全局唯一

### 会员续费规则

- 用户无会员：到期时间 = 当前时间 + 套餐天数
- 用户已有会员：到期时间 = 原到期时间 + 套餐天数（叠加续费）

## 实施细节

### 关键目录结构

```
/Users/neo/Desktop/neopay/
├── main.py                     # [NEW] 项目入口、路由注册、服务启动、全局中间件、定时任务注册
├── config.py                   # [NEW] 全局配置（数据库、域名、密钥、支付配置、加密密钥、定时任务参数）
├── scheduler.py                # [NEW] 定时任务核心（日志自动清理任务）
├── requirements.txt            # [NEW] 所有依赖清单
├── .gitignore                  # [NEW] 忽略文件配置
├── LICENSE                     # [NEW] MIT开源协议文件
├── README.md                   # [NEW] 项目介绍、部署、安全接入文档、接口文档
├── install.sql                 # [NEW] 数据库初始化脚本
├── dev-log/                    # [NEW] 开发日志目录
├── app/
│   ├── __init__.py             # [NEW] 应用初始化
│   ├── models/                 # [NEW] 所有数据库模型
│   │   ├── __init__.py
│   │   ├── admin.py           # [NEW] 管理员表模型
│   │   ├── product.py         # [NEW] 产品表模型
│   │   ├── plan.py            # [NEW] 套餐表模型
│   │   ├── order.py           # [NEW] 订单表模型
│   │   ├── vip.py             # [NEW] 会员表模型
│   │   ├── pay_config.py      # [NEW] 支付配置表模型
│   │   ├── system.py          # [NEW] 系统配置表模型
│   │   ├── log.py             # [NEW] 日志表模型
│   │   └── admin_oper_log.py  # [NEW] 操作审计日志模型
│   ├── api/                    # [NEW] 对外开放API接口
│   │   ├── __init__.py
│   │   ├── plan.py            # [NEW] 套餐列表接口
│   │   ├── user.py            # [NEW] 用户会员接口
│   │   ├── order.py           # [NEW] 订单接口
│   │   └── notify.py          # [NEW] 支付回调接口
│   ├── admin/                  # [NEW] 后台管理接口
│   │   ├── __init__.py
│   │   ├── login.py           # [NEW] 登录接口
│   │   ├── dashboard.py       # [NEW] 仪表盘接口
│   │   ├── product.py         # [NEW] 产品管理接口
│   │   ├── plan.py            # [NEW] 套餐管理接口
│   │   ├── order.py           # [NEW] 订单管理接口
│   │   ├── vip.py             # [NEW] 会员管理接口
│   │   ├── pay.py             # [NEW] 支付配置接口
│   │   └── system.py          # [NEW] 系统设置接口
│   ├── core/                   # [NEW] 核心工具、中间件（安全加固）
│   │   ├── __init__.py
│   │   ├── sign.py           # [NEW] 安全签名算法（含nonce+时间戳校验）
│   │   ├── response.py       # [NEW] 统一返回格式、统一错误码封装
│   │   ├── middleware.py     # [NEW] 全局安全中间件（限流、防重放、CORS、安全头）
│   │   ├── aes.py            # [NEW] AES-256加密解密工具
│   │   ├── csrf.py           # [NEW] CSRF防护工具
│   │   └── utils.py          # [NEW] 通用工具函数、参数校验、时间处理
│   ├── pay/                    # [NEW] 支付核心封装
│   │   ├── __init__.py
│   │   ├── wechat.py         # [NEW] 微信V3支付封装（IP白名单+幂等）
│   │   └── alipay.py         # [NEW] 支付宝支付封装（IP白名单+幂等）
│   └── service/                # [NEW] 业务逻辑层
│       ├── __init__.py
│       ├── order_service.py   # [NEW] 订单业务逻辑
│       ├── vip_service.py     # [NEW] 会员业务逻辑
│       ├── stat_service.py    # [NEW] 统计业务逻辑
│       ├── log_service.py     # [NEW] 审计日志、系统日志清理服务
│       └── scheduler_service.py # [NEW] 定时任务业务逻辑
├── templates/                  # [NEW] 前端页面模板
│   ├── admin/                  # [NEW] 后台管理页面
│   │   ├── base.html          # [NEW] 后台基础模板（含CSRF Token）
│   │   ├── login.html         # [NEW] 登录页面
│   │   ├── dashboard.html     # [NEW] 仪表盘页面
│   │   ├── product.html       # [NEW] 产品管理页面
│   │   ├── plan.html          # [NEW] 套餐管理页面
│   │   ├── order.html         # [NEW] 订单管理页面
│   │   ├── vip.html           # [NEW] 会员管理页面
│   │   ├── pay_config.html    # [NEW] 支付配置页面
│   │   └── system.html        # [NEW] 系统设置页面
│   └── pay.html                # [NEW] 统一支付页面（XSS防护、防抖、轮询）
└── static/                     # [NEW] 静态资源、css、js、图片
    ├── css/
    │   └── custom.css         # [NEW] 自定义样式
    ├── js/
    │   ├── admin.js           # [NEW] 后台通用JS
    │   └── pay.js             # [NEW] 支付页面JS（轮询、防抖）
    └── img/
        └── logo.png            # [NEW] 项目Logo（如有）
```

## 架构设计

### 系统架构图

```mermaid
graph TB
    subgraph "第三方业务后端"
        A[第三方产品后端]
    end
    
    subgraph "NeoPay 付费中台"
        B[接入层<br/>API路由 + 安全中间件<br/>签名校验 + 防重放 + 限流]
        C[业务层<br/>Service服务<br/>订单/会员/统计/日志]
        D[支付层<br/>微信V3/支付宝封装<br/>IP白名单 + 幂等]
        E[数据层<br/>SQLAlchemy ORM<br/>AES加密存储]
    end
    
    subgraph "数据存储"
        F[(MySQL 8.0<br/>10张表)]
        G[(Redis<br/>缓存/限流/Nonce)]
    end
    
    subgraph "支付平台"
        H[微信支付V3]
        I[支付宝]
    end
    
    A -->|API请求+签名| B
    B -->|参数校验| C
    C -->|订单创建| D
    D -->|调用支付| H
    D -->|调用支付| I
    H -->|支付回调| B
    I -->|支付回调| B
    B -->|校验Nonce| G
    C --> E
    E --> F
    C --> G
```

### 数据流设计

1. **API请求流**：第三方后端 → 签名校验 → 参数校验 → 业务逻辑 → 数据库操作 → 返回结果
2. **支付流**：创建订单 → 生成支付页 → 用户扫码支付 → 支付回调 → 验签 → 更新订单 → 更新会员
3. **后台管理流**：登录 → CSRF验证 → 业务操作 → 审计日志 → 数据库更新
4. **定时任务流**：每日凌晨2点 → 清理过期日志 → 保留审计日志

## 依赖清单

```
fastapi>=0.104.0
uvicorn>=0.24.0
sqlalchemy>=2.0.0
pymysql>=1.1.0
bcrypt>=4.0.1
python-alipay-sdk>=3.2.0
wechatpayv3>=1.3.0
pycryptodome>=3.19.0
jinja2>=3.1.0
python-multipart>=0.0.6
redis>=5.0.0
apscheduler>=3.10.4
```

## 设计风格

采用现代化后台管理界面设计，基于Bootstrap5构建响应式布局。整体风格简洁、专业、易用，适合企业级商用场景。后台界面采用经典的三栏布局（顶部导航+侧边菜单+主内容区），支付页面采用居中卡片式设计。

## 后台管理页面设计

### 登录页面 (login.html)

- 居中卡片式登录框，带轻微阴影和圆角
- 顶部显示系统Logo和网站名称（从系统配置读取）
- 用户名、密码输入框，带图标提示
- CSRF Token隐藏字段防护
- 错误提示信息用红色alert组件展示
- 页面背景使用浅灰色（#F5F7FA）

### 后台基础模板 (base.html)

- 顶部导航栏：左侧网站名称，右侧管理员信息和退出按钮
- 左侧菜单栏：固定宽度240px，包含图标+文字
- 仪表盘
- 产品管理
- 套餐管理
- 订单管理
- 会员管理
- 支付配置
- 系统设置
- 主内容区：面包屑导航 + 页面内容
- 底部版权信息（从系统配置读取）
- 所有页面隐藏CSRF Token字段

### 仪表盘页面 (dashboard.html)

- 顶部统计卡片行：产品数、套餐数、订单数、会员数（不同颜色）
- 近期订单列表：表格展示最近10条订单
- 系统状态信息卡片：数据库状态、Redis状态、磁盘使用等

### 数据列表页面（产品、套餐、订单、会员）

- 顶部操作栏：左侧新增按钮，右侧搜索表单
- 数据表格：Bootstrap表格样式，支持分页
- 操作列：编辑按钮（模态框）、启用/禁用开关、删除确认
- 编辑模态框：表单验证、提交确认、CSRF防护

### 支付配置页面 (pay_config.html)

- 两个卡片分别配置微信V3和支付宝
- 表单控件：输入框（密码类型）、开关（启用/禁用）
- 配置提交后自动AES-256加密入库
- 修改操作记录审计日志

### 系统设置页面 (system.html)

- 表单布局：网站名称、版权信息、主域名、日志保留天数、接口限流次数
- 保存按钮，带确认提示

## 统一支付页面设计 (pay.html)

### 页面布局

- 居中支付卡片，最大宽度500px
- 顶部：产品名称、套餐名称
- 中部：支付金额（大字体突出显示）
- 支付方式选择：微信支付、支付宝支付（选项卡切换）
- 二维码展示区：居中显示，支持PC端扫码
- 底部：支付倒计时、支付状态提示

### 交互设计

- 防重复提交：点击支付后按钮锁定3秒
- 轮询订单状态：每3秒查询一次订单状态
- 支付成功：弹窗提示（Bootstrap Modal），自动跳转return_url
- 超时处理：订单超时自动失效提示，显示联系方式
- 全局XSS过滤、参数转义

## 响应式设计

- 电脑端（>992px）：宽屏布局，侧边菜单常驻
- 平板端（768-992px）：可折叠侧边菜单
- 手机端（<768px）：顶部汉堡菜单，垂直布局，表格横向滚动，垂直布局，表格横向滚动