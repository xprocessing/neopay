"""
统计业务逻辑服务模块
"""
from typing import Any, Dict, Tuple

from sqlalchemy import func
from sqlalchemy.orm import Session

from app.models.product import Product
from app.models.plan import Plan
from app.models.order import Order
from app.models.vip import UserVip
from app.core.response import success


def get_dashboard_stats(
    db: Session
) -> Tuple[bool, Dict[str, Any]]:
    """
    获取后台仪表盘统计数据
    
    :param db: 数据库 Session
    :return: (是否成功, 响应数据)
    """
    # 1. 产品数量
    product_count = db.query(Product).count()
    
    # 2. 套餐数量
    plan_count = db.query(Plan).count()
    
    # 3. 订单数量
    order_count = db.query(Order).count()
    
    # 4. 会员数量
    vip_count = db.query(UserVip).count()
    
    # 5. 今日订单数量
    from datetime import datetime, timedelta
    today_start = datetime.now().replace(hour=0, minute=0, second=0, microsecond=0)
    today_order_count = db.query(Order).filter(
        Order.created_at >= today_start
    ).count()
    
    # 6. 支付成功订单数量
    paid_order_count = db.query(Order).filter(
        Order.pay_status == 1
    ).count()
    
    # 7. 支付成功率
    pay_success_rate = 0
    if order_count > 0:
        pay_success_rate = round(paid_order_count / order_count * 100, 2)
    
    return True, success({
        "product_count": product_count,
        "plan_count": plan_count,
        "order_count": order_count,
        "vip_count": vip_count,
        "today_order_count": today_order_count,
        "pay_success_rate": pay_success_rate,
    })


def get_recent_orders(
    db: Session,
    limit: int = 10
) -> Tuple[bool, Dict[str, Any]]:
    """
    获取近期订单列表
    
    :param db: 数据库 Session
    :param limit: 返回数量
    :return: (是否成功, 响应数据)
    """
    # 查询近期订单
    orders = db.query(Order).order_by(
        Order.created_at.desc()
    ).limit(limit).all()
    
    # 构建响应数据
    order_list = []
    for order in orders:
        order_list.append({
            "order_no": order.order_no,
            "app_id": order.app_id,
            "user_id": order.user_id,
            "amount": float(order.amount),
            "pay_type": order.pay_type,
            "pay_status": order.pay_status,
            "created_at": order.created_at.strftime("%Y-%m-%d %H:%M:%S"),
            "pay_time": order.pay_time.strftime("%Y-%m-%d %H:%M:%S") if order.pay_time else "",
        })
    
    return True, success({
        "orders": order_list,
    })
