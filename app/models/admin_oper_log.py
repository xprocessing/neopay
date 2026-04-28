"""
后台操作审计日志表模型
"""
from sqlalchemy import Column, Integer, String, Text, DateTime
from sqlalchemy.sql import func

from app.models import Base


class AdminOperLog(Base):
    """
    后台操作审计日志表模型
    
    字段：
    - id: 主键ID
    - admin_username: 操作管理员账号
    - oper_ip: 操作IP
    - oper_type: 新增/编辑/删除/修改
    - oper_content: 操作内容
    - before_value: 操作前数据
    - after_value: 操作后数据
    - created_at: 操作时间
    """
    __tablename__ = "neopay_admin_oper_log"
    __table_args__ = {"comment": "后台操作审计日志表"}
    
    id = Column(Integer, primary_key=True, comment="主键ID")
    admin_username = Column(String(32), nullable=False, comment="操作管理员账号")
    oper_ip = Column(String(50), nullable=False, comment="操作IP")
    oper_type = Column(String(20), nullable=False, comment="新增/编辑/删除/修改")
    oper_content = Column(String(255), nullable=False, comment="操作内容")
    before_value = Column(Text, default="", comment="操作前数据")
    after_value = Column(Text, default="", comment="操作后数据")
    created_at = Column(DateTime, default=func.now(), comment="操作时间")
    
    def __repr__(self):
        return f"<AdminOperLog(id={self.id}, admin_username={self.admin_username}, oper_type={self.oper_type})>"
