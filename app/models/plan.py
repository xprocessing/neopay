"""
会员套餐表模型
"""
from sqlalchemy import Column, Integer, String, DECIMAL, TinyInteger, DateTime, Index
from sqlalchemy.sql import func

from app.models import Base


class Plan(Base):
    """
    会员套餐表模型
    
    字段：
    - id: 主键ID
    - app_id: 所属产品ID
    - name: 套餐名称
    - price: 套餐价格
    - days: 有效天数
    - sort: 排序权重
    - status: 1启用 0禁用
    - created_at: 创建时间
    - updated_at: 更新时间
    """
    __tablename__ = "neopay_plan"
    __table_args__ = (
        Index("idx_app_id", "app_id"),
        {"comment": "会员套餐表"}
    )
    
    id = Column(Integer, primary_key=True, comment="主键ID")
    app_id = Column(String(40), nullable=False, comment="所属产品ID")
    name = Column(String(60), nullable=False, comment="套餐名称")
    price = Column(DECIMAL(10, 2), nullable=False, default=0.00, comment="套餐价格")
    days = Column(Integer, nullable=False, default=0, comment="有效天数")
    sort = Column(Integer, default=0, comment="排序权重")
    status = Column(TinyInteger, default=1, comment="1启用 0禁用")
    created_at = Column(DateTime, default=func.now(), comment="创建时间")
    updated_at = Column(DateTime, default=func.now(), onupdate=func.now(), comment="更新时间")
    
    def __repr__(self):
        return f"<Plan(id={self.id}, name={self.name}, price={self.price})>"
