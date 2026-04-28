"""
日志表模型：支付操作日志、API访问日志
"""
from sqlalchemy import Column, Integer, String, Text, DateTime, Index
from sqlalchemy.sql import func

from app.models import Base


class PayLog(Base):
    """
    支付操作日志表模型
    
    字段：
    - id: 主键ID
    - order_no: 订单号
    - content: 日志内容
    - created_at: 创建时间
    """
    __tablename__ = "neopay_pay_log"
    __table_args__ = (
        Index("idx_order_no", "order_no"),
        {"comment": "支付操作日志表"}
    )
    
    id = Column(Integer, primary_key=True, comment="主键ID")
    order_no = Column(String(40), default="", comment="订单号")
    content = Column(Text, nullable=False, comment="日志内容")
    created_at = Column(DateTime, default=func.now(), comment="创建时间")
    
    def __repr__(self):
        return f"<PayLog(id={self.id}, order_no={self.order_no})>"


class ApiLog(Base):
    """
    API访问日志表模型
    
    字段：
    - id: 主键ID
    - app_id: 请求产品ID
    - api: 请求接口地址
    - ip: 请求IP
    - created_at: 创建时间
    """
    __tablename__ = "neopay_api_log"
    __table_args__ = (
        Index("idx_app_id", "app_id"),
        {"comment": "API访问日志表"}
    )
    
    id = Column(Integer, primary_key=True, comment="主键ID")
    app_id = Column(String(40), default="", comment="请求产品ID")
    api = Column(String(100), nullable=False, comment="请求接口地址")
    ip = Column(String(50), nullable=False, comment="请求IP")
    created_at = Column(DateTime, default=func.now(), comment="创建时间")
    
    def __repr__(self):
        return f"<ApiLog(id={self.id}, api={self.api}, ip={self.ip})>"
