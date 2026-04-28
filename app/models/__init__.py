"""
数据库模型初始化模块
导入所有模型，创建 SQLAlchemy Base 和 Session
"""
from sqlalchemy import create_engine
from sqlalchemy.ext.declarative import declarative_base
from sqlalchemy.orm import sessionmaker

from config import SQLALCHEMY_DATABASE_URL

# 创建 SQLAlchemy 引擎
engine = create_engine(
    SQLALCHEMY_DATABASE_URL,
    pool_pre_ping=True,  # 连接池预检查
    pool_recycle=3600,    # 连接回收时间（秒）
    echo=False,            # 生产环境关闭 SQL 日志
)

# 创建 SessionLocal 类
SessionLocal = sessionmaker(autocommit=False, autoflush=False, bind=engine)

# 创建 Base 类
Base = declarative_base()

# 导入所有模型，确保它们被注册到 Base
from app.models.admin import Admin
from app.models.product import Product
from app.models.plan import Plan
from app.models.order import Order
from app.models.vip import UserVip
from app.models.pay_config import PayConfig
from app.models.system import SystemConfig
from app.models.log import PayLog, ApiLog
from app.models.admin_oper_log import AdminOperLog

# 创建所有表（如果不存在）
def create_tables():
    """创建所有数据库表"""
    Base.metadata.create_all(bind=engine)


def get_db():
    """
    获取数据库 Session（生成器）
    用于 FastAPI 依赖注入
    """
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()
