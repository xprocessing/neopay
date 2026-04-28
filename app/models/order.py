"""
支付订单表模型
"""
from sqlalchemy import Column, Integer, String, DECIMAL, TinyInteger, DateTime, Index, UniqueConstraint
from sqlalchemy.sql import func

from app.models import Base


class Order(Base):
    """
    支付订单表模型
    
    字段：
    - id: 主键ID
    - order_no: 平台唯一订单号
    - app_id: 所属产品ID
    - user_id: 第三方用户唯一ID
    - plan_id: 购买套餐ID
    - amount: 支付金额
    - pay_type: wechat/alipay
    - pay_status: 0待支付 1已支付
    - pay_time: 支付完成时间
    - trade_no: 支付平台交易号
    - return_url: 支付成功跳转地址
    - created_at: 创建时间
    - updated_at: 更新时间
    """
    __tablename__ = "neopay_order"
    __table_args__ = (
        UniqueConstraint("order_no", name="uk_order_no"),
        Index("idx_app_user", "app_id", "user_id"),
        Index("idx_created_at", "created_at"),
        {"comment": "支付订单表"}
    )
    
    id = Column(Integer, primary_key=True, comment="主键ID")
    order_no = Column(String(40), nullable=False, unique=True, comment="平台唯一订单号")
    app_id = Column(String(40), nullable=False, comment="所属产品ID")
    user_id = Column(String(64), nullable=False, comment="第三方用户唯一ID")
    plan_id = Column(Integer, nullable=False, comment="购买套餐ID")
    amount = Column(DECIMAL(10, 2), nullable=False, comment="支付金额")
    pay_type = Column(String(20), nullable=False, default="", comment="wechat/alipay")
    pay_status = Column(TinyInteger, default=0, comment="0待支付 1已支付")
    pay_time = Column(DateTime, nullable=True, comment="支付完成时间")
    trade_no = Column(String(100), default="", comment="支付平台交易号")
    return_url = Column(String(255), default="", comment="支付成功跳转地址")
    created_at = Column(DateTime, default=func.now(), comment="创建时间")
    updated_at = Column(DateTime, default=func.now(), onupdate=func.now(), comment="更新时间")
    
    def __repr__(self):
        return f"<Order(id={self.id}, order_no={self.order_no}, pay_status={self.pay_status})>"
