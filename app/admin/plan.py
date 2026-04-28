"""
后台管理：套餐管理接口
"""
from fastapi import APIRouter, Request, Form, Depends
from sqlalchemy.orm import Session

from app.models import get_db
from app.models.plan import Plan
from app.models.product import Product
from app.admin.login import check_admin_login
from app.core.response import success, error
from app.core.utils import get_client_ip
from app.service.log_service import add_admin_oper_log

admin_router = APIRouter()


@admin_router.get("/admin/plan")
async def plan_page(request: Request, db: Session = Depends(get_db)):
    """
    套餐管理页面
    """
    # 检查管理员是否登录
    if not check_admin_login(request):
        from starlette.responses import RedirectResponse
        return RedirectResponse(url="/admin/login", status_code=302)
    
    # 查询套餐列表
    plans = db.query(Plan).order_by(Plan.id.desc()).all()
    
    # 查询启用产品列表（用于下拉选择）
    products = db.query(Product).filter(Product.status == 1).all()
    
    from fastapi.templating import Jinja2Templates
    templates = Jinja2Templates(directory="templates")
    
    return templates.TemplateResponse("admin/plan.html", {
        "request": request,
        "plans": plans,
        "products": products,
        "admin_username": request.session.get("admin_username", ""),
    })


@admin_router.post("/admin/api/plan/add")
async def plan_add(
    request: Request,
    app_id: str = Form(...),
    name: str = Form(...),
    price: str = Form(...),
    days: str = Form(...),
    sort: int = Form(0),
    status: int = Form(1),
    db: Session = Depends(get_db)
):
    """
    新增套餐
    """
    # 检查管理员是否登录
    if not check_admin_login(request):
        return error(3001, "未登录")
    
    # 参数校验
    if not name or not price or not days:
        return error(3001, "套餐名称、价格、天数不能为空")
    
    # 验证价格
    try:
        price_float = float(price)
        if price_float < 0:
            return error(3001, "价格不能为负数")
    except ValueError:
        return error(3001, "价格格式错误")
    
    # 验证天数
    try:
        days_int = int(days)
        if days_int < 0:
            return error(3001, "天数不能为负数")
    except ValueError:
        return error(3001, "天数格式错误")
    
    # 创建套餐
    new_plan = Plan(
        app_id=app_id,
        name=name,
        price=price_float,
        days=days_int,
        sort=sort,
        status=status,
    )
    
    db.add(new_plan)
    db.commit()
    
    # 添加操作审计日志
    add_admin_oper_log(
        db=db,
        admin_username=request.session.get("admin_username", ""),
        oper_ip=get_client_ip(request),
        oper_type="新增",
        oper_content=f"新增套餐: {name}",
        after_value=f"app_id: {app_id}, price: {price}, days: {days}",
    )
    
    return success()


@admin_router.post("/admin/api/plan/edit")
async def plan_edit(
    request: Request,
    plan_id: int = Form(...),
    app_id: str = Form(...),
    name: str = Form(...),
    price: str = Form(...),
    days: str = Form(...),
    sort: int = Form(0),
    status: int = Form(1),
    db: Session = Depends(get_db)
):
    """
    编辑套餐
    """
    # 检查管理员是否登录
    if not check_admin_login(request):
        return error(3001, "未登录")
    
    # 参数校验
    if not name or not price or not days:
        return error(3001, "套餐名称、价格、天数不能为空")
    
    # 验证价格
    try:
        price_float = float(price)
        if price_float < 0:
            return error(3001, "价格不能为负数")
    except ValueError:
        return error(3001, "价格格式错误")
    
    # 验证天数
    try:
        days_int = int(days)
        if days_int < 0:
            return error(3001, "天数不能为负数")
    except ValueError:
        return error(3001, "天数格式错误")
    
    # 查询套餐
    plan = db.query(Plan).filter(Plan.id == plan_id).first()
    
    if not plan:
        return error(3001, "套餐不存在")
    
    # 记录修改前数据
    before_value = f"name: {plan.name}, price: {plan.price}, days: {plan.days}"
    
    # 更新套餐
    plan.app_id = app_id
    plan.name = name
    plan.price = price_float
    plan.days = days_int
    plan.sort = sort
    plan.status = status
    plan.updated_at = from_datetime_import_datetime_now()
    
    db.commit()
    
    # 添加操作审计日志
    add_admin_oper_log(
        db=db,
        admin_username=request.session.get("admin_username", ""),
        oper_ip=get_client_ip(request),
        oper_type="编辑",
        oper_content=f"编辑套餐: {name}",
        before_value=before_value,
        after_value=f"app_id: {app_id}, price: {price}, days: {days}",
    )
    
    return success()
