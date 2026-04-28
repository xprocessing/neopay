# NeoPay 开源付费中台

[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Python](https://img.shields.io/badge/Python-3.10+-green.svg)](https://www.python.org/)
[![FastAPI](https://img.shields.io/badge/FastAPI-0.104+-teal.svg)](https://fastapi.tiangolo.com/)

NeoPay 是一个开源、通用、零代码快速接入的多产品付费中台系统。支持网站、桌面软件、APP、小程序等多终端接入，提供统一的付费、会员、订单管理功能。

## 核心特性

- **多产品统一管理**：支持多个产品同时接入，每个产品拥有独立的 `app_id` 和 `app_key`
- **会员套餐管理**：灵活的套餐配置，支持价格、有效期、排序等设置
- **统一支付接入**：封装微信支付 V3 和支付宝官方原生支付，提供统一支付页面
- **订单管理**：完整的订单生命周期管理，支持查询、补单、导出
- **会员权益管理**：自动计算会员有效期，支持叠加续费
- **安全加固**：防重放攻击、防伪造签名、防 SQL 注入、防 XSS、防 CSRF、幂等防护、IP 白名单、数据 AES-256 加密、操作审计日志
- **后台管理**：基于 Bootstrap 5 的管理后台，包含数据统计、产品管理、套餐管理、订单管理、会员管理、支付配置、系统设置
- **定时任务**：基于 APScheduler 的日志自动清理任务
- **对外开放 API**：REST API 接口，支持第三方后端安全接入

## 技术栈

| 类别 | 技术 |
|------|------|
| 后端框架 | FastAPI (Python 3.10+) |
| ORM | SQLAlchemy 2.0+ |
| 数据库 | MySQL 8.0 |
| 缓存 | Redis |
| 模板引擎 | Jinja2 |
| 前端框架 | Bootstrap 5 |
| 支付 SDK | wechatpayv3 / python-alipay-sdk |
| 定时任务 | APScheduler |
| 安全加密 | bcrypt / pycryptodome |

## 快速开始

### 1. 环境准备

- Python 3.10+
- MySQL 8.0+
- Redis 5.0+

### 2. 克隆项目

```bash
git clone https://github.com/yourusername/neopay.git
cd neopay
```

### 3. 安装依赖

```bash
pip install -r requirements.txt
```

### 4. 配置环境变量

创建 `.env` 文件或直接修改 `config.py` 中的环境变量：

```bash
export NEOPAY_DB_PASS="your_db_password"
export NEOPAY_AES_KEY="Your32ByteSecretKeyForAES!!"
export NEOPAY_SECRET_KEY="your-secret-key"
```

> ⚠️ **重要**：生产环境务必通过环境变量设置敏感配置，禁止硬编码！

### 5. 初始化数据库

```bash
mysql -u root -p < install.sql
```

### 6. 启动服务

```bash
uvicorn main:app --host 0.0.0.0 --port 8000 --reload
```

访问 `http://localhost:8000/admin` 进入后台管理页面。

默认管理员账号：
- 用户名：`admin`
- 密码：`admin123`（首次登录后请立即修改）

## 项目结构

```
neopay/
├── main.py                 # 项目入口
├── config.py               # 全局配置
├── scheduler.py            # 定时任务
├── requirements.txt        # 依赖清单
├── install.sql             # 数据库初始化脚本
├── app/
│   ├── models/             # 数据库模型
│   ├── api/                # 对外开放 API 接口
│   ├── admin/              # 后台管理接口
│   ├── core/               # 核心工具、安全中间件
│   ├── pay/                # 支付核心封装
│   └── service/            # 业务逻辑层
├── templates/              # 前端页面模板
└── static/                 # 静态资源
```

## 对外开放 API

基础路径：`https://your-domain.com/api`

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/plan/list` | GET | 获取产品套餐列表 |
| `/api/user/check` | POST | 校验用户会员状态 |
| `/api/user/info` | POST | 获取用户会员详情 |
| `/api/order/create` | POST | 创建支付订单 |
| `/api/order/query` | POST | 查询订单状态 |
| `/api/pay/notify/wechat` | POST | 微信支付回调 |
| `/api/pay/notify/alipay` | POST | 支付宝支付回调 |

所有 API 必须携带 `app_id`、`timestamp`、`nonce`、`sign` 四个公共参数。

### 签名算法

1. 剔除空值参数和 `sign` 参数
2. 参数按键名 ASCII 升序排序
3. 拼接为 `key1=value1&key2=value2` 格式
4. 尾部拼接 `&app_key=xxx`
5. MD5 加密后转大写

## 安全规范

- 所有敏感配置（支付密钥、私钥等）**AES-256 加密入库**，禁止明文存储
- 所有 API 请求必须携带 `nonce` + `timestamp`，防重放攻击
- 支付回调执行**幂等性校验**，杜绝重复加会员
- 后台所有操作启用 **CSRF Token 防护**
- 全局接口限流：单 IP 每秒最大 5 次请求
- 所有敏感操作记录**审计日志**，全程可追溯

## 系统配置说明

| 配置键名 | 说明 | 默认值 |
|----------|------|--------|
| `site_name` | 网站后台名称 | NeoPay 付费中台 |
| `site_copyright` | 底部版权信息 | © 2026 NeoPay |
| `domain` | 项目主域名 | pay.gongziyu.com |
| `log_retention_days` | 日志保留天数 | 30 |
| `request_timeout` | 接口请求超时时间（秒） | 10 |
| `api_limit_num` | 接口每秒限流次数 | 5 |

## 部署建议

- **强制 HTTPS 部署**，适配支付官方回调要求
- 开启 HSTS 强制加密
- 配置独立 AES 加密密钥，禁止默认密钥上线
- 使用反向代理（Nginx 等）进行负载均衡
- 定期备份数据库

## 开源协议

本项目基于 **MIT 开源协议**，允许免费商用、二次开发、二次分发。

约束条件：
- 开源分发版本禁止移除项目原始版权声明
- 二次商用打包可自定义品牌，无需付费
- 禁止用于违法违规付费场景

## 贡献指南

欢迎提交 Issue 和 Pull Request！

## 作者

NeoPay Team

## 更新日志

详见 [dev-log](./dev-log/) 目录。
