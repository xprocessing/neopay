"""
系统配置表模型
"""
from sqlalchemy import Column, Integer, String, Text, UniqueConstraint

from app.models import Base


class SystemConfig(Base):
    """
    系统配置表模型
    
    字段：
    - id: 主键ID
    - config_key: 配置键名
    - config_value: 配置值
    """
    __tablename__ = "neopay_system"
    __table_args__ = (
        UniqueConstraint("config_key", name="uk_config_key"),
        {"comment": "系统配置表"}
    )
    
    id = Column(Integer, primary_key=True, comment="主键ID")
    config_key = Column(String(50), nullable=False, unique=True, comment="配置键名")
    config_value = Column(Text, nullable=False, comment="配置值")
    
    def __repr__(self):
        return f"<SystemConfig(id={self.id}, config_key={self.config_key})>"
