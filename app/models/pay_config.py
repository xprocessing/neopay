"""
支付渠道加密配置表模型
"""
from sqlalchemy import Column, Integer, String, Text, TinyInteger, DateTime
from sqlalchemy.sql import func

from app.models import Base


class PayConfig(Base):
    """
    支付渠道加密配置表模型
    
    字段：
    - id: 主键ID
    - pay_code: 支付渠道标识 wechat/alipay
    - config: AES-256加密存储JSON配置，禁止明文
    - status: 1启用 0禁用
    - updated_at: 更新时间
    """
    __tablename__ = "neopay_pay_config"
    __table_args__ = (
        UniqueConstraint("pay_code", name="uk_pay_code"),
        {"comment": "支付渠道加密配置表"}
    )
    
    id = Column(Integer, primary_key=True, comment="主键ID")
    pay_code = Column(String(30), nullable=False, unique=True, comment="支付渠道标识 wechat/alipay")
    config = Column(Text, nullable=False, comment="AES-256加密存储JSON配置，禁止明文")
    status = Column(TinyInteger, default=1, comment="1启用 0禁用")
    updated_at = Column(DateTime, default=func.now(), onupdate=func.now(), comment="更新时间")
    
    def __repr__(self):
        return f"<PayConfig(id={self.id}, pay_code={self.pay_code}, status={self.status})>"
