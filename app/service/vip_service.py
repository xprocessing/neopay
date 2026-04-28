"""
会员业务逻辑服务模块
"""
from datetime import datetime
from typing import Any, Dict, Optional, Tuple

from sqlalchemy.orm import Session

from app.models.vip import UserVip
from app.models.product import Product
from app.core.response import success, error
from app.core.utils import get_current_datetime, add_days


def check_user_vip(
    db: Session,
    app_id: str,
    user_id: str
) -> Tuple[bool, Dict[str, Any]]:
    """
    校验用户会员状态
    
    :param db: 数据库 Session
    :param app_id: 产品 ID
    :param user_id: 用户 ID
    :return: (是否成功, 响应数据)
    """
    # 1. 校验产品是否存在
    product = db.query(Product).filter(
        Product.app_id == app_id,
        Product.status == 1
    ).first()
    
    if not product:
        return False, error(1004)
    
    # 2. 查询用户会员
    user_vip = db.query(UserVip).filter(
        UserVip.app_id == app_id,
        UserVip.user_id == user_id
    ).first()
    
    # 3. 判断会员状态
    is_vip = False
    expire_time = None
    
    if user_vip:
        # 检查是否过期
        if user_vip.expire_time > get_current_datetime():
            is_vip = True
            expire_time = user_vip.expire_time
    
    return True, success({
        "is_vip": is_vip,
        "expire_time": expire_time.strftime("%Y-%m-%d %H:%M:%S") if expire_time else "",
    })


def get_user_vip_info(
    db: Session,
    app_id: str,
    user_id: str
) -> Tuple[bool, Dict[str, Any]]:
    """
    获取用户会员详情
    
    :param db: 数据库 Session
    :param app_id: 产品 ID
    :param user_id: 用户 ID
    :return: (是否成功, 响应数据)
    """
    # 1. 校验产品是否存在
    product = db.query(Product).filter(
        Product.app_id == app_id,
        Product.status == 1
    ).first()
    
    if not product:
        return False, error(1004)
    
    # 2. 查询用户会员
    user_vip = db.query(UserVip).filter(
        UserVip.app_id == app_id,
        UserVip.user_id == user_id
    ).first()
    
    # 3. 构建响应数据
    if not user_vip:
        return True, success({
            "is_vip": False,
            "expire_time": "",
            "create_time": "",
            "remaining_days": 0,
        })
    
    # 计算剩余天数
    now = get_current_datetime()
    remaining_days = 0
    if user_vip.expire_time > now:
        remaining_days = (user_vip.expire_time - now).days
    
    return True, success({
        "is_vip": user_vip.expire_time > now,
        "expire_time": user_vip.expire_time.strftime("%Y-%m-%d %H:%M:%S"),
        "create_time": user_vip.created_at.strftime("%Y-%m-%d %H:%M:%S"),
        "remaining_days": remaining_days,
    })


def add_vip(
    db: Session,
    app_id: str,
    user_id: str,
    days: int
) -> Tuple[bool, str]:
    """
    为用户添加会员（叠加续费）
    
    规则：
    - 用户无会员：到期时间 = 当前时间 + 套餐天数
    - 用户已有会员：到期时间 = 原到期时间 + 套餐天数（叠加续费）
    
    :param db: 数据库 Session
    :param app_id: 产品 ID
    :param user_id: 用户 ID
    :param days: 会员天数
    :return: (是否成功, 错误信息)
    """
    # 查询用户会员
    user_vip = db.query(UserVip).filter(
        UserVip.app_id == app_id,
        UserVip.user_id == user_id
    ).first()
    
    now = get_current_datetime()
    
    if not user_vip:
        # 用户无会员：到期时间 = 当前时间 + 套餐天数
        expire_time = add_days(now, days)
        
        # 创建会员记录
        new_vip = UserVip(
            app_id=app_id,
            user_id=user_id,
            expire_time=expire_time,
            created_at=now,
            updated_at=now,
        )
        
        db.add(new_vip)
    else:
        # 用户已有会员：到期时间 = 原到期时间 + 套餐天数（叠加续费）
        # 如果已过期，则从当前时间开始计算
        if user_vip.expire_time < now:
            base_time = now
        else:
            base_time = user_vip.expire_time
        
        user_vip.expire_time = add_days(base_time, days)
        user_vip.updated_at = now
    
    db.commit()
    
    return True, ""


def get_vip_by_user(
    db: Session,
    app_id: str,
    user_id: str
) -> Optional[UserVip]:
    """
    根据产品和用户 ID 获取会员记录
    
    :param db: 数据库 Session
    :param app_id: 产品 ID
    :param user_id: 用户 ID
    :return: UserVip 对象或 None
    """
    return db.query(UserVip).filter(
        UserVip.app_id == app_id,
        UserVip.user_id == user_id
    ).first()
