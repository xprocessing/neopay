"""
后台管理：订单管理接口
"""
from fastapi import APIRouter, Request, Form, Depends
from sqlalchemy.orm import Session

from app.models import get_db
from app.models.order import Order
from app.models.plan import Plan
from app.models.product import Product
from app.admin.login import check_admin_login
from app.core.response import success, error
from app.core.utils import get_client_ip, get_current_datetime
from app.service.log_service import add_admin_oper_log

admin_router = APIRouter()


@admin_router.get("/admin/order")
async def order_page(request: Request, db: Session = Depends(get_db)):
    """
    订单管理页面
    """
    # 检查管理员是否登录
    if not check_admin_login(request):
        from starlette.responses import RedirectResponse
        return RedirectResponse(url="/admin/login", status_code=302)
    
    # 查询订单列表（分页）
    page = int(request.query_params.get("page", 1))
    page_size = 20
    
    query = db.query(Order).order_by(Order.id.desc())
    total = query.count()
    orders = query.offset((page - 1) * page_size).limit(page_size).all()
    
    from fastapi.templating import Jinja2Templates
    templates = Jinja2Templates(directory="templates")
    
    return templates.TemplateResponse("admin/order.html", {
        "request": request,
        "orders": orders,
        "total": total,
        "page": page,
        "page_size": page_size,
        "admin_username": request.session.get("admin_username", ""),
    })


@admin_router.post("/admin/api/order/manual-complete")
async def order_manual_complete(
    request: Request,
    order_no: str = Form(...),
    trade_no: str = Form(""),
    db: Session = Depends(get_db)
):
    """
    手动补单
    """
    # 检查管理员是否登录
    if not check_admin_login(request):
        return error(3001, "未登录")
    
    # 查询订单
    order = db.query(Order).filter(Order.order_no == order_no).first()
    
    if not order:
        return error(2001)
    
    # 检查订单是否已支付
    if order.pay_status == 1:
        return error(2002)
    
    # 更新订单状态
    order.pay_status = 1
    order.pay_time = get_current_datetime()
    order.trade_no = trade_no
    order.updated_at = get_current_datetime()
    
    db.commit()
    
    # 添加会员时长
    from app.service.vip_service import add_vip
    plan = db.query(Plan).filter(Plan.id == order.plan_id).first()
    if plan:
        add_vip(db, order.app_id, order.user_id, plan.days)
    
    # 添加操作审计日志
    add_admin_oper_log(
        db=db,
        admin_username=request.session.get("admin_username", ""),
        oper_ip=get_client_ip(request),
        oper_type="编辑",
        oper_content=f"手动补单: {order_no}",
    )
    
    return success()
