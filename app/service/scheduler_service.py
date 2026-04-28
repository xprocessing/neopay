"""
定时任务业务逻辑模块
"""
from datetime import datetime
from typing import Any, Dict, Tuple

from sqlalchemy.orm import Session

from app.service.log_service import clean_old_logs
from app.core.response import success, error


def run_daily_log_cleanup(
    db: Session
) -> Tuple[bool, str]:
    """
    执行每日日志清理任务
    
    执行周期：每日凌晨 2 点自动执行
    清理规则：自动删除创建时间超过系统配置 log_retention_days（默认 30 天）的支付日志、API 访问日志
    保留规则：后台审计日志永久保留，不自动清理
    
    :param db: 数据库 Session
    :return: (是否成功, 清理结果信息)
    """
    try:
        # 调用日志清理服务
        success, result_msg = clean_old_logs(db)
        
        # 添加执行日志
        print(f"[{datetime.now().strftime('%Y-%m-%d %H:%M:%S')}] 定时任务执行：{result_msg}")
        
        return success, result_msg
    
    except Exception as e:
        error_msg = f"定时任务执行失败：{str(e)}"
        print(f"[{datetime.now().strftime('%Y-%m-%d %H:%M:%S')}] {error_msg}")
        
        return False, error_msg
