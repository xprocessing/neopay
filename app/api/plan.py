"""
对外开放 API：套餐列表接口
"""
from typing import Any, Dict

from fastapi import APIRouter, Request, Depends
from sqlalchemy.orm import Session

from app.models import get_db
from app.models.product import Product
from app.models.plan import Plan
from app.core.sign import verify_request_sign
from app.core.response import success, error
from app.core.utils import get_client_ip, add_api_log

api_router = APIRouter()


@api_router.get("/plan/list")
async def plan_list(
    request: Request,
    app_id: str = None,
    timestamp: str = None,
    nonce: str = None,
    sign: str = None,
    db: Session = Depends(get_db)
):
    """
    获取产品套餐列表
    
    请求参数：公共参数（app_id、timestamp、nonce、sign）
    
    :return: 套餐列表
    """
    # 构建参数字典
    params = {
        "app_id": app_id,
        "timestamp": timestamp,
        "nonce": nonce,
        "sign": sign,
    }
    
    # 添加 API 访问日志
    add_api_log(db, app_id or "", "/api/plan/list", get_client_ip(request))
    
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
    
    # 查询套餐列表
    plans = db.query(Plan).filter(
        Plan.app_id == app_id,
        Plan.status == 1
    ).order_by(Plan.sort.desc()).all()
    
    # 构建响应数据
    plan_list = []
    for plan in plans:
        plan_list.append({
            "id": plan.id,
            "app_id": plan.app_id,
            "name": plan.name,
            "price": float(plan.price),
            "days": plan.days,
            "sort": plan.sort,
            "status": plan.status,
        })
    
    return success(plan_list)
