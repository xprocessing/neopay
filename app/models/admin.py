"""
管理员表模型
"""
from sqlalchemy import Column, Integer, String, DateTime
from sqlalchemy.sql import func

from app.models import Base


class Admin(Base):
    """
    管理员表模型
    
    字段：
    - id: 主键ID
    - username: 管理员账号
    - password: bcrypt加密密码
    - last_login_ip: 最后登录IP
    - last_login_time: 最后登录时间
    - created_at: 创建时间
    """
    __tablename__ = "neopay_admin"
    __table_args__ = {"comment": "管理员表"}
    
    id = Column(Integer, primary_key=True, comment="主键ID")
    username = Column(String(32), nullable=False, unique=True, comment="管理员账号")
    password = Column(String(100), nullable=False, comment="bcrypt加密密码")
    last_login_ip = Column(String(50), default="", comment="最后登录IP")
    last_login_time = Column(DateTime, nullable=True, comment="最后登录时间")
    created_at = Column(DateTime, default=func.now(), comment="创建时间")
    
    def __repr__(self):
        return f"<Admin(id={self.id}, username={self.username})>"
