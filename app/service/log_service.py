"""
审计日志、系统日志清理服务模块
"""
from datetime import datetime, timedelta
from typing import Any, Dict, Tuple

from sqlalchemy import func
from sqlalchemy.orm import Session

from app.models.log import PayLog, ApiLog
from app.models.admin_oper_log import AdminOperLog
from app.core.response import success, error
from config import LOG_RETENTION_DAYS


def add_pay_log(
    db: Session,
    order_no: str,
    content: str
) -> None:
    """
    添加支付操作日志
    
    :param db: 数据库 Session
    :param order_no: 订单号
    :param content: 日志内容
    """
    log = PayLog(
        order_no=order_no,
        content=content,
        created_at=datetime.now(),
    )
    
    db.add(log)
    db.commit()


def add_api_log(
    db: Session,
    app_id: str,
    api: str,
    ip: str
) -> None:
    """
    添加 API 访问日志
    
    :param db: 数据库 Session
    :param app_id: 请求产品 ID
    :param api: 请求接口地址
    :param ip: 请求 IP
    """
    log = ApiLog(
        app_id=app_id,
        api=api,
        ip=ip,
        created_at=datetime.now(),
    )
    
    db.add(log)
    db.commit()


def add_admin_oper_log(
    db: Session,
    admin_username: str,
    oper_ip: str,
    oper_type: str,
    oper_content: str,
    before_value: str = "",
    after_value: str = ""
) -> None:
    """
    添加后台操作审计日志
    
    :param db: 数据库 Session
    :param admin_username: 操作管理员账号
    :param oper_ip: 操作 IP
    :param oper_type: 操作类型（新增/编辑/删除/修改）
    :param oper_content: 操作内容
    :param before_value: 操作前数据
    :param after_value: 操作后数据
    """
    log = AdminOperLog(
        admin_username=admin_username,
        oper_ip=oper_ip,
        oper_type=oper_type,
        oper_content=oper_content,
        before_value=before_value,
        after_value=after_value,
        created_at=datetime.now(),
    )
    
    db.add(log)
    db.commit()


def clean_old_logs(
    db: Session,
    retention_days: int = None
) -> Tuple[bool, str]:
    """
    清理过期日志
    
    规则：
    - 自动删除创建时间超过 retention_days 的支付日志、API 访问日志
    - 后台审计日志永久保留，不自动清理
    
    :param db: 数据库 Session
    :param retention_days: 日志保留天数（默认使用系统配置）
    :return: (是否成功, 清理结果信息)
    """
    if retention_days is None:
        retention_days = LOG_RETENTION_DAYS
    
    # 计算过期时间
    expire_time = datetime.now() - timedelta(days=retention_days)
    
    # 1. 清理过期支付日志
    pay_log_count = db.query(PayLog).filter(
        PayLog.created_at < expire_time
    ).count()
    
    db.query(PayLog).filter(
        PayLog.created_at < expire_time
    ).delete()
    
    # 2. 清理过期 API 访问日志
    api_log_count = db.query(ApiLog).filter(
        ApiLog.created_at < expire_time
    ).count()
    
    db.query(ApiLog).filter(
        ApiLog.created_at < expire_time
    ).delete()
    
    # 提交事务
    db.commit()
    
    result_msg = f"清理完成：支付日志 {pay_log_count} 条，API 访问日志 {api_log_count} 条"
    
    return True, result_msg
