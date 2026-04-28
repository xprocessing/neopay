"""
对外开放 API：用户会员接口
"""
from typing import Any, Dict

from fastapi import APIRouter, Request, Form, Depends
from sqlalchemy.orm import Session

from app.models import get_db
from app.models.product import Product
from app.core.sign import verify_request_sign
from app.core.response import success, error
from app.core.utils import get_client_ip, add_api_log
from app.service.vip_service import check_user_vip, get_user_vip_info

api_router = APIRouter()


@api_router.post("/user/check")
async def user_check(
    request: Request,
    app_id: str = Form(None),
    user_id: str = Form(None),
    timestamp: str = Form(None),
    nonce: str = Form(None),
    sign: str = Form(None),
    db: Session = Depends(get_db)
):
    """
    校验用户会员状态
    
    请求参数：user_id（必填）+ 公共参数
    
    :return: 会员状态
    """
    # 构建参数字典
    params = {
        "app_id": app_id,
        "user_id": user_id,
        "timestamp": timestamp,
        "nonce": nonce,
        "sign": sign,
    }
    
    # 添加 API 访问日志
    add_api_log(db, app_id or "", "/api/user/check", get_client_ip(request))
    
    # 参数校验
    if not user_id:
        return error(3001, "user_id 参数不能为空")
    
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
    success, result = check_user_vip(db, app_id, user_id)
    
    return result


@api_router.post("/user/info")
async def user_info(
    request: Request,
    app_id: str = Form(None),
    user_id: str = Form(None),
    timestamp: str = Form(None),
    nonce: str = Form(None),
    sign: str = Form(None),
    db: Session = Depends(get_db)
):
    """
    获取用户会员详情
    
    请求参数：user_id（必填）+ 公共参数
    
    :return: 会员详情
    """
    # 构建参数字典
    params = {
        "app_id": app_id,
        "user_id": user_id,
        "timestamp": timestamp,
        "nonce": nonce,
        "sign": sign,
    }
    
    # 添加 API 访问日志
    add_api_log(db, app_id or "", "/api/user/info", get_client_ip(request))
    
    # 参数校验
    if not user_id:
        return error(3001, "user_id 参数不能为空")
    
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
    success, result = get_user_vip_info(db, app_id, user_id)
    
    return result
