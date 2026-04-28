"""
接入产品表模型
"""
from sqlalchemy import Column, Integer, String, TinyInteger, DateTime
from sqlalchemy.sql import func

from app.models import Base


class Product(Base):
    """
    接入产品表模型
    
    字段：
    - id: 主键ID
    - app_id: 产品唯一标识
    - app_key: 产品接口密钥
    - name: 产品名称
    - logo: 产品logo地址
    - status: 1启用 0禁用
    - created_at: 创建时间
    - updated_at: 更新时间
    """
    __tablename__ = "neopay_product"
    __table_args__ = {"comment": "接入产品表"}
    
    id = Column(Integer, primary_key=True, comment="主键ID")
    app_id = Column(String(40), nullable=False, unique=True, comment="产品唯一标识")
    app_key = Column(String(64), nullable=False, comment="产品接口密钥")
    name = Column(String(60), nullable=False, comment="产品名称")
    logo = Column(String(255), default="", comment="产品logo地址")
    status = Column(TinyInteger, default=1, comment="1启用 0禁用")
    created_at = Column(DateTime, default=func.now(), comment="创建时间")
    updated_at = Column(DateTime, default=func.now(), onupdate=func.now(), comment="更新时间")
    
    def __repr__(self):
        return f"<Product(id={self.id}, app_id={self.app_id}, name={self.name})>"
