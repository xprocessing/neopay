"""
用户会员权益表模型
"""
from sqlalchemy import Column, Integer, String, DateTime, UniqueConstraint
from sqlalchemy.sql import func

from app.models import Base


class UserVip(Base):
    """
    用户会员权益表模型
    
    字段：
    - id: 主键ID
    - app_id: 所属产品ID
    - user_id: 第三方用户唯一ID
    - expire_time: 会员到期时间
    - created_at: 创建时间
    - updated_at: 更新时间
    """
    __tablename__ = "neopay_user_vip"
    __table_args__ = (
        UniqueConstraint("app_id", "user_id", name="uk_app_user"),
        {"comment": "用户会员权益表"}
    )
    
    id = Column(Integer, primary_key=True, comment="主键ID")
    app_id = Column(String(40), nullable=False, comment="所属产品ID")
    user_id = Column(String(64), nullable=False, comment="第三方用户唯一ID")
    expire_time = Column(DateTime, nullable=False, comment="会员到期时间")
    created_at = Column(DateTime, default=func.now(), comment="创建时间")
    updated_at = Column(DateTime, default=func.now(), onupdate=func.now(), comment="更新时间")
    
    def __repr__(self):
        return f"<UserVip(id={self.id}, app_id={self.app_id}, user_id={self.user_id})>"
