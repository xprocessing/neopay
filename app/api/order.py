"""
对外开放 API：订单接口
"""
from typing import Any, Dict

from fastapi import APIRouter, Request, Form, Depends
from sqlalchemy.orm import Session

from app.models import get_db
from app.models.product import Product
from app.core.sign import verify_request_sign
from app.core.response import success, error
from app.core.utils import get_client_ip, add_api_log
from app.service.order_service import create_order, query_order

api_router = APIRouter()


@api_router.post("/order/create")
async def order_create(
    request: Request,
    app_id: str = Form(None),
    user_id: str = Form(None),
    plan_id: str = Form(None),
    pay_type: str = Form(None),
    return_url: str = Form(""),
    timestamp: str = Form(None),
    nonce: str = Form(None),
    sign: str = Form(None),
    db: Session = Depends(get_db)
):
    """
    创建支付订单
    
    请求参数：user_id、plan_id、pay_type、return_url（选填）+ 公共参数
    
    :return: 订单信息
    """
    # 构建参数字典
    params = {
        "app_id": app_id,
        "user_id": user_id,
        "plan_id": plan_id,
        "pay_type": pay_type,
        "return_url": return_url,
        "timestamp": timestamp,
        "nonce": nonce,
        "sign": sign,
    }
    
    # 添加 API 访问日志
    add_api_log(db, app_id or "", "/api/order/create", get_client_ip(request))
    
    # 参数校验
    if not user_id or not plan_id or not pay_type:
        return error(3001, "缺少必需参数: user_id, plan_id, pay_type")
    
    # 获取产品信息（用于获取 app_key）
    product = db.query(Product).filter(
        Product.app_id == app_id,
        Product.status == 1
    ).first()
    
    if not product:
        return error(1004)
    
    # 验证签名、时间戳、nonce
    verify_result = verify_request_sign(params, product.app_key)
    if verify_result["code"]!= 0:
        return verify_result
    
    # 调用业务逻辑
    success, result = create_order(
        db, app_id, user_id,
        int(plan_id) if plan_id.isdigit() else 0,
        pay_type, return_url
    )
    
    return result


@api_router.post("/order/query")
async def order_query(
    request: Request,
    app_id: str = Form(None),
    order_no: str = Form(None),
    timestamp: str = Form(None),
    nonce: str = Form(None),
    sign: str = Form(None),
    db: Session = Depends(get_db)
):
    """
    查询订单状态
    
    请求参数：order_no（必填）+ 公共参数
    
    :return: 订单状态
    """
    # 构建参数字典
    params = {
        "app_id": app_id,
        "order_no": order_no,
        "timestamp": timestamp,
        "nonce": nonce,
        "sign": sign,
    }
    
    # 添加 API 访问日志
    add_api_log(db, app_id or "", "/api/order/query", get_client_ip(request))
    
    # 参数校验
    if not order_no:
        return error(3001, "缺少必需参数: order_no")
    
    # 获取产品信息（用于获取 app_key）
    product = db.query(Product).filter(
        Product.app_id == app_id,
        Product.status == 1
    ).first()
    
    if not product:
        return error(1004)
    
    # 验证签名、时间戳、nonce
    verify_result = verify_request_sign(params, product.app_key)
    if verify_result["code"]!= 0:
        return verify_result
    
    # 调用业务逻辑
    success, result = query_order(db, app_id, order_no)
    
    return result
