#!/bin/bash
# ============================================
# NeoPay 一键部署脚本（用于腾讯云宝塔面板）
# 用法:
#   chmod +x deploy.sh
#   ./deploy.sh
# ============================================

set -e

# ========== 配置区域（请按实际情况修改）==========
APP_NAME="neopay"
DEPLOY_DIR="/www/wwwroot/${APP_NAME}"
JAR_NAME="${APP_NAME}.jar"
BACKUP_DIR="${DEPLOY_DIR}/backups"

# 数据库配置
DB_NAME="neopay"
DB_USER="neopay"
DB_PASSWORD="your_mysql_password"

# 环境变量
export MYSQL_PASSWORD="${DB_PASSWORD}"
export REDIS_PASSWORD="your_redis_password"
export NEOPAY_AES_KEY="your_32_char_aes_key_here_123456"
export NEOPAY_JWT_SECRET="your_jwt_secret_change_this"
export NEOPAY_DOMAIN="https://your-domain.com"

# ========== 颜色输出 ==========
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

info()  { echo -e "${GREEN}[INFO]${NC} $1"; }
warn()  { echo -e "${YELLOW}[WARN]${NC} $1"; }
error() { echo -e "${RED}[ERROR]${NC} $1"; }

# ========== 步骤 1: 检查环境 ==========
check_env() {
    info "===== 检查运行环境 ====="

    # 检查 Java
    if command -v java &> /dev/null; then
        java_version=$(java -version 2>&1 | head -1)
        info "Java: ${java_version}"
    else
        error "Java 未安装！请在宝塔面板 - 软件商店 搜索并安装 Java"
        exit 1
    fi

    # 检查 MySQL
    if command -v mysql &> /dev/null; then
        info "MySQL client: 已安装"
    else
        warn "MySQL client 未安装，尝试使用宝塔 MySQL"
    fi

    # 检查 Redis
    if command -v redis-cli &> /dev/null; then
        info "Redis client: 已安装"
    else
        warn "Redis client 未安装，尝试使用宝塔 Redis"
    fi
}

# ========== 步骤 2: 创建部署目录 ==========
setup_dirs() {
    info "===== 创建目录结构 ====="
    mkdir -p "${DEPLOY_DIR}/logs"
    mkdir -p "${BACKUP_DIR}"
    info "目录已创建: ${DEPLOY_DIR}"
}

# ========== 步骤 3: 初始化数据库 ==========
init_database() {
    info "===== 初始化数据库 ====="
    echo ""
    warn "请先在宝塔面板中完成以下操作："
    echo "  1. 打开 宝塔面板 -> 数据库 -> 添加数据库"
    echo "  2. 数据库名: ${DB_NAME}"
    echo "  3. 用户名: ${DB_USER}"
    echo "  4. 密码: ${DB_PASSWORD}"
    echo "  5. 点击创建"
    echo ""
    read -p "数据库创建完成后，按 Enter 继续导入表结构..."

    if [ -f "install.sql" ]; then
        mysql -u"${DB_USER}" -p"${DB_PASSWORD}" -h 127.0.0.1 "${DB_NAME}" < install.sql
        info "数据库表结构导入完成！"
    else
        error "install.sql 文件未找到，请确认脚本在项目根目录运行"
        exit 1
    fi
}

# ========== 步骤 4: 构建项目 ==========
build_project() {
    info "===== 构建项目 ====="

    # 检查 Maven
    if command -v mvn &> /dev/null; then
        info "使用本地 Maven 构建..."
        mvn clean package -DskipTests -q
    else
        warn "本地 Maven 未安装，请在本地构建后上传 JAR 文件"
        warn "本地构建命令: mvn clean package -DskipTests"
        echo ""
        read -p "请上传 target/neopay.jar 到 ${DEPLOY_DIR}，然后按 Enter 继续..."
    fi

    # 复制 JAR 到部署目录
    if [ -f "target/${JAR_NAME}" ]; then
        # 备份旧版本
        if [ -f "${DEPLOY_DIR}/${JAR_NAME}" ]; then
            backup_name="${JAR_NAME}.$(date +%Y%m%d_%H%M%S).bak"
            cp "${DEPLOY_DIR}/${JAR_NAME}" "${BACKUP_DIR}/${backup_name}"
            info "已备份旧版本: ${backup_name}"
        fi
        cp "target/${JAR_NAME}" "${DEPLOY_DIR}/${JAR_NAME}"
        info "JAR 已部署到: ${DEPLOY_DIR}/${JAR_NAME}"
    else
        error "target/${JAR_NAME} 未找到，构建失败"
        exit 1
    fi
}

# ========== 步骤 5: 启动服务 ==========
start_service() {
    info "===== 启动服务 ====="

    # 检查是否已有进程在运行
    PID=$(pgrep -f "${JAR_NAME}" || true)
    if [ -n "$PID" ]; then
        warn "发现已有 NeoPay 进程 (PID: ${PID})，正在停止..."
        kill -15 "$PID" 2>/dev/null || true
        sleep 3
        # 强制停止
        if kill -0 "$PID" 2>/dev/null; then
            kill -9 "$PID" 2>/dev/null || true
        fi
        info "已停止旧进程"
    fi

    # 启动服务
    cd "${DEPLOY_DIR}"
    nohup java -Xms512m -Xmx1024m \
        -jar "${JAR_NAME}" \
        --spring.profiles.active=prod \
        > "${DEPLOY_DIR}/logs/startup.log" 2>&1 &

    # 等待启动
    sleep 5
    NEW_PID=$(pgrep -f "${JAR_NAME}" || true)
    if [ -n "$NEW_PID" ]; then
        info "NeoPay 已启动！PID: ${NEW_PID}"
        info "启动日志: ${DEPLOY_DIR}/logs/startup.log"
        info "应用日志: ${DEPLOY_DIR}/logs/neopay.log"
    else
        error "启动失败，请检查日志: ${DEPLOY_DIR}/logs/startup.log"
        exit 1
    fi
}

# ========== 步骤 6: 检查状态 ==========
check_status() {
    info "===== 检查服务状态 ====="
    sleep 3

    # 检查进程
    PID=$(pgrep -f "${JAR_NAME}" || true)
    if [ -n "$PID" ]; then
        info "进程状态: 运行中 (PID: ${PID})"
    else
        error "进程状态: 未运行"
        return 1
    fi

    # 检查端口
    if command -v ss &> /dev/null; then
        if ss -tlnp | grep -q ":8000"; then
            info "端口 8000: 已监听"
        else
            warn "端口 8000: 未监听"
        fi
    fi

    # HTTP 健康检查
    if curl -s -o /dev/null -w "%{http_code}" http://127.0.0.1:8000/admin/login | grep -q "200"; then
        info "HTTP 响应: 正常"
    else
        warn "HTTP 响应异常，服务可能还在启动中..."
        warn "查看日志: tail -f ${DEPLOY_DIR}/logs/neopay.log"
    fi

    echo ""
    info "=========================================="
    info "  NeoPay 部署完成！"
    info "  后台地址: ${NEOPAY_DOMAIN}/admin/login"
    info "  默认账号: admin"
    info "  默认密码: admin123"
    info "=========================================="
    echo ""
    warn "请务必在宝塔面板 - 安全 中放行端口 8000"
    warn "或配置 Nginx 反向代理后关闭 8000 端口外网访问"
}

# ========== 主流程 ==========
main() {
    echo ""
    echo "============================================"
    echo "    NeoPay 一键部署脚本"
    echo "    适用于 腾讯云 + 宝塔面板"
    echo "============================================"
    echo ""

    # 检查是否为 root
    if [ "$EUID" -ne 0 ]; then
        error "请以 root 用户运行此脚本（宝塔默认使用 root）"
        exit 1
    fi

    check_env
    setup_dirs
    init_database
    build_project
    start_service
    check_status
}

main "$@"
