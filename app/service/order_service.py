"""
订单业务逻辑服务模块
"""
from datetime import datetime
from typing import Any, Dict, Optional, Tuple

from sqlalchemy.orm import Session

from app.models.order import Order
from app.models.product import Product
from app.models.plan import Plan
from app.core.response import success, error, ERROR_CODES
from app.core.utils import get_current_datetime, generate_order_no
from config import PAY_TIMEOUT_SECONDS


def create_order(
    db: Session,
    app_id: str,
    user_id: str,
    plan_id: int,
    pay_type: str,
    return_url: str = ""
) -> Tuple[bool, Dict[str, Any]]:
    """
    创建支付订单
    
    :param db: 数据库 Session
    :param app_id: 产品 ID
    :param user_id: 第三方用户唯一 ID
    :param plan_id: 套餐 ID
    :param pay_type: 支付方式 alipay/wechat
    :param return_url: 支付成功跳转地址
    :return: (是否成功, 响应数据)
    """
    # 1. 校验产品是否存在且启用
    product = db.query(Product).filter(
        Product.app_id == app_id,
        Product.status == 1
    ).first()
    
    if not product:
        return False, error(1004)
    
    # 2. 校验套餐是否存在且启用
    plan = db.query(Plan).filter(
        Plan.id == plan_id,
        Plan.app_id == app_id,
        Plan.status == 1
    ).first()
    
    if not plan:
        return False, error(3001, "套餐不存在或已禁用")
    
    # 3. 校验支付方式
    if pay_type not in ["alipay", "wechat"]:
        return False, error(3001, "不支持的支付方式")
    
    # 4. 生成唯一订单号
    order_no = generate_order_no()
    
    # 5. 创建订单
    new_order = Order(
        order_no=order_no,
        app_id=app_id,
        user_id=user_id,
        plan_id=plan_id,
        amount=plan.price,
        pay_type=pay_type,
        pay_status=0,
        return_url=return_url,
        created_at=get_current_datetime(),
        updated_at=get_current_datetime(),
    )
    
    db.add(new_order)
    db.commit()
    db.refresh(new_order)
    
    # 6. 生成支付页链接
    from config import DOMAIN
    pay_url = f"https://{DOMAIN}/pay/{order_no}"
    
    return True, success({
        "order_no": order_no,
        "pay_url": pay_url,
        "amount": float(plan.price),
        "plan_name": plan.name,
    })


def query_order(
    db: Session,
    app_id: str,
    order_no: str
) -> Tuple[bool, Dict[str, Any]]:
    """
    查询订单状态
    
    :param db: 数据库 Session
    :param app_id: 产品 ID
    :param order_no: 订单号
    :return: (是否成功, 响应数据)
    """
    # 1. 查询订单
    order = db.query(Order).filter(
        Order.order_no == order_no,
        Order.app_id == app_id
    ).first()
    
    if not order:
        return False, error(2001)
    
    # 2. 构建响应数据
    return True, success({
        "order_no": order.order_no,
        "pay_status": order.pay_status,
        "amount": float(order.amount),
        "pay_type": order.pay_type,
        "trade_no": order.trade_no,
        "pay_time": order.pay_time.strftime("%Y-%m-%d %H:%M:%S") if order.pay_time else "",
    })


def get_order_by_no(db: Session, order_no: str) -> Optional[Order]:
    """
    根据订单号获取订单对象
    
    :param db: 数据库 Session
    :param order_no: 订单号
    :return: Order 对象或 None
    """
    return db.query(Order).filter(Order.order_no == order_no).first()


def update_order_paid(
    db: Session,
    order_no: str,
    trade_no: str
) -> Tuple[bool, str]:
    """
    更新订单为已支付状态
    
    :param db: 数据库 Session
    :param order_no: 订单号
    :param trade_no: 支付平台交易号
    :return: (是否成功, 错误信息)
    """
    order = get_order_by_no(db, order_no)
    
    if not order:
        return False, "订单不存在"
    
    # 幂等检查：如果订单已支付，直接返回成功
    if order.pay_status == 1:
        return True, "订单已支付"
    
    # 更新订单状态
    order.pay_status = 1
    order.pay_time = get_current_datetime()
    order.trade_no = trade_no
    order.updated_at = get_current_datetime()
    
    db.commit()
    
    return True, ""


def get_orders_by_user(
    db: Session,
    app_id: str,
    user_id: str,
    page: int = 1,
    page_size: int = 20
) -> Dict[str, Any]:
    """
    获取用户订单列表
    
    :param db: 数据库 Session
    :param app_id: 产品 ID
    :param user_id: 用户 ID
    :param page: 页码
    :param page_size: 每页数量
    :return: 订单列表数据
    """
    # 查询订单
    query = db.query(Order).filter(
        Order.app_id == app_id,
        Order.user_id == user_id
    ).order_by(Order.created_at.desc())
    
    # 分页
    total = query.count()
    orders = query.offset((page - 1) * page_size).limit(page_size).all()
    
    # 构建响应数据
    order_list = []
    for order in orders:
        order_list.append({
            "order_no": order.order_no,
            "amount": float(order.amount),
            "pay_type": order.pay_type,
            "pay_status": order.pay_status,
            "plan_id": order.plan_id,
            "created_at": order.created_at.strftime("%Y-%m-%d %H:%M:%S"),
            "pay_time": order.pay_time.strftime("%Y-%m-%d %H:%M:%S") if order.pay_time else "",
        })
    
    return success({
        "total": total,
        "page": page,
        "page_size": page_size,
        "orders": order_list,
    })
