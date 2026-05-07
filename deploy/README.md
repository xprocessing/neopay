# NeoPay 腾讯云宝塔面板部署指南

## 目录结构

```
deploy/
├── README.md           # 本部署文档
├── deploy.sh           # 一键部署脚本
├── neopay.service      # systemd 服务文件（进程守护）
├── neopay.nginx.conf   # Nginx 反向代理配置示例
```

---

## 一、准备工作（在宝塔面板操作）

### 1.1 安装运行环境

| 软件 | 安装方式 | 说明 |
|------|----------|------|
| **Java 21** | 宝塔面板 → 软件商店 → 搜索 "Java" → 安装 | 建议安装 **Temurin JDK 21** |
| **MySQL 8.0+** | 宝塔面板 → 软件商店 → 搜索 "MySQL" → 安装 | 已有则跳过 |
| **Redis 6.0+** | 宝塔面板 → 软件商店 → 搜索 "Redis" → 安装 | 已有则跳过 |
| **Nginx** | 宝塔面板 → 软件商店 → 搜索 "Nginx" → 安装 | 用于反向代理 |

> **注意**: 腾讯云默认安全组会拦截端口，需要在腾讯云控制台 → 安全组中放行端口。

### 1.2 创建数据库

1. 打开 宝塔面板 → **数据库**
2. 点击 **添加数据库**
3. 填写：
   - 数据库名：`neopay`
   - 用户名：`neopay`
   - 密码：**设置一个复杂密码**（记录备用）
4. 点击创建

---

## 二、部署方式（任选其一）

### 方式 A：一键部署脚本（推荐）

在服务器上执行以下命令：

```bash
# 1. 上传项目到服务器
# 在本地打包
cd /Users/neo/Library/Mobile Documents/com~apple~CloudDocs/neopay
mvn clean package -DskipTests

# 2. 将整个项目目录上传到服务器的 /www/wwwroot/ 下
# 可以使用宝塔面板的文件管理器上传，或使用 scp 命令

# 3. SSH 登录服务器
ssh root@your-server-ip

# 4. 进入项目目录
cd /www/wwwroot/neopay

# 5. 先编辑 deploy.sh 修改配置参数
vi deploy.sh  # 修改数据库密码、域名等配置

# 6. 赋予执行权限并运行
chmod +x deploy/deploy.sh
bash deploy/deploy.sh
```

### 方式 B：手动部署

```bash
# 1. 在本地打包
cd /Users/neo/Library/Mobile Documents/com~apple~CloudDocs/neopay
mvn clean package -DskipTests

# 2. 在服务器创建目录
mkdir -p /www/wwwroot/neopay/logs

# 3. 上传文件到服务器
# 上传 target/neopay.jar 到 /www/wwwroot/neopay/
# 上传 install.sql 到 /www/wwwroot/neopay/

# 4. 导入数据库
mysql -u neopay -p -h 127.0.0.1 neopay < /www/wwwroot/neopay/install.sql

# 5. 启动服务（手动设置环境变量）
export MYSQL_PASSWORD="你的数据库密码"
export REDIS_PASSWORD="你的redis密码"
export NEOPAY_AES_KEY="32位AES密钥"
export NEOPAY_JWT_SECRET="JWT签名密钥"
export NEOPAY_DOMAIN="https://你的域名.com"

cd /www/wwwroot/neopay
nohup java -Xms512m -Xmx1024m \
    -jar neopay.jar \
    --spring.profiles.active=prod \
    > logs/startup.log 2>&1 &
```

---

## 三、配置进程守护（推荐）

为防止进程意外退出，建议使用 systemd 管理服务。

### 3.1 使用 systemd

```bash
# 1. 修改 deploy/neopay.service 中的环境变量
vi deploy/neopay.service

# 2. 复制到 systemd 目录
cp deploy/neopay.service /etc/systemd/system/

# 3. 重新加载并启动
systemctl daemon-reload
systemctl enable neopay
systemctl start neopay

# 4. 查看状态
systemctl status neopay

# 5. 查看日志
journalctl -u neopay -f
```

### 3.2 常用命令

```bash
# 启动
systemctl start neopay

# 停止
systemctl stop neopay

# 重启
systemctl restart neopay

# 查看状态
systemctl status neopay

# 查看实时日志
journalctl -u neopay -f

# 查看应用日志
tail -f /www/wwwroot/neopay/logs/neopay.log
```

---

## 四、配置 Nginx 反向代理

### 4.1 在宝塔面板配置

1. 打开 宝塔面板 → **网站** → **添加站点**
2. 填写你的域名，选择 **纯静态**（PHP版本选"纯静态"）
3. 创建成功后，点击 **设置** → **配置文件**
4. 将 `deploy/neopay.nginx.conf` 的内容复制进去（替换 your-domain.com 为你的域名）
5. 或者直接在宝塔面板中设置反向代理：
   - 网站设置 → **反向代理** → **添加反向代理**
   - 代理名称：`neopay`
   - 目标 URL：`http://127.0.0.1:8000`
   - 发送域名：`$host`
   - 点击保存

### 4.2 配置 SSL 证书（HTTPS）

在宝塔面板中：
1. 网站设置 → **SSL**
2. 选择 **Let's Encrypt** 或上传已有证书
3. 开启 **强制 HTTPS**

### 4.3 安全配置

配置完成后，建议在宝塔面板 → **安全** 中设置：
- 放行端口：8000（仅允许内网访问，或直接不放行外网端口）
- 如果配置了 Nginx 反向代理，可以不对外开放 8000 端口

> **最佳实践**: 只开放 80 和 443 端口，所有请求通过 Nginx 转发到内网的 8000 端口。

---

## 五、验证部署

### 5.1 检查服务状态

```bash
# 检查进程
ps aux | grep neopay

# 检查端口
ss -tlnp | grep 8000

# 检查 HTTP 响应
curl -s -o /dev/null -w "%{http_code}" http://127.0.0.1:8000/admin/login
```

### 5.2 访问后台

浏览器打开：`https://你的域名/admin/login`

- 默认账号：`admin`
- 默认密码：`admin123`

---

## 六、更新部署

```bash
# 1. 在本地重新打包
cd /Users/neo/Library/Mobile Documents/com~apple~CloudDocs/neopay
mvn clean package -DskipTests

# 2. 上传新的 JAR 到服务器
scp target/neopay.jar root@your-server-ip:/www/wwwroot/neopay/

# 3. 重启服务
# 方式一：systemd
ssh root@your-server-ip "systemctl restart neopay"

# 方式二：查找进程并重启
ssh root@your-server-ip "kill -9 \$(pgrep -f neopay.jar) && \
    cd /www/wwwroot/neopay && \
    nohup java -jar neopay.jar --spring.profiles.active=prod > logs/startup.log 2>&1 &"
```

---

## 七、环境变量说明

| 变量名 | 必填 | 说明 | 示例 |
|--------|------|------|------|
| `MYSQL_PASSWORD` | ✅ | MySQL 数据库密码 | `NeoPay@2026` |
| `REDIS_PASSWORD` | ❌ | Redis 密码（无则留空） | `your_redis_pwd` |
| `NEOPAY_AES_KEY` | ✅ | 32位 AES-256 加密密钥 | `0123456789abcdef0123456789abcdef` |
| `NEOPAY_JWT_SECRET` | ✅ | JWT 签名密钥 | `MySecureJwtKeyForNeoPay2026` |
| `NEOPAY_DOMAIN` | ✅ | 部署域名 | `https://pay.yourdomain.com` |

> **安全提醒**: 生产环境 `NEOPAY_AES_KEY` 和 `NEOPAY_JWT_SECRET` 必须使用强随机字符串，不要使用示例值！

---

## 八、注意事项

1. **Java 版本**: 本项目需要 **JDK 21**，宝塔软件商店可能默认安装 JDK 8/11，请确认安装正确版本
2. **MySQL 连接**: 使用 `127.0.0.1` 而非 `localhost` 可强制走 TCP 连接
3. **Redis 密码**: 如果 Redis 设置了密码，需要在 `application-prod.yml` 中配置
4. **日志轮转**: 日志会自动保留 30 天，也可以配置 logrotate
5. **内存**: 建议服务器内存 ≥ 2GB，JVM 推荐分配 512MB~1GB
6. **支付宝/微信支付**: 部署完成后，在后台配置支付参数
