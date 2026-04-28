"""
后台管理：会员管理接口
"""
from fastapi import APIRouter, Request, Form, Depends
from sqlalchemy.orm import Session

from app.models import get_db
from app.models.vip import UserVip
from app.models.product import Product
from app.admin.login import check_admin_login
from app.core.response import success, error
from app.core.utils import get_client_ip, get_current_datetime, add_days
from app.service.log_service import add_admin_oper_log

admin_router = APIRouter()


@admin_router.get("/admin/vip")
async def vip_page(request: Request, db: Session = Depends(get_db)):
    """
    会员管理页面
    """
    # 检查管理员是否登录
    if not check_admin_login(request):
        from starlette.responses import RedirectResponse
        return RedirectResponse(url="/admin/login", status_code=302)
    
    # 查询会员列表（分页）
    page = int(request.query_params.get("page", 1))
    page_size = 20
    
    query = db.query(UserVip).order_by(UserVip.id.desc())
    total = query.count()
    vips = query.offset((page - 1) * page_size).limit(page_size).all()
    
    from fastapi.templating import Jinja2Templates
    templates = Jinja2Templates(directory="templates")
    
    return templates.TemplateResponse("admin/vip.html", {
        "request": request,
        "vips": vips,
        "total": total,
        "page": page,
        "page_size": page_size,
        "admin_username": request.session.get("admin_username", ""),
    })


@admin_router.post("/admin/api/vip/add-days")
async def vip_add_days(
    request: Request,
    vip_id: int = Form(...),
    days: int = Form(...),
    db: Session = Depends(get_db)
):
    """
    手动续费（叠加天数）
    """
    # 检查管理员是否登录
    if not check_admin_login(request):
        return error(3001, "未登录")
    
    # 查询会员
    vip = db.query(UserVip).filter(UserVip.id == vip_id).first()
    
    if not vip:
        return error(3001, "会员记录不存在")
    
    # 记录修改前数据
    before_value = f"expire_time: {vip.expire_time}"
    
    # 叠加天数
    vip.expire_time = add_days(vip.expire_time, days)
    vip.updated_at = get_current_datetime()
    
    db.commit()
    
    # 添加操作审计日志
    add_admin_oper_log(
        db=db,
        admin_username=request.session.get("admin_username", ""),
        oper_ip=get_client_ip(request),
        oper_type="编辑",
        oper_content=f"手动续费: {vip.user_id}, 叠加 {days} 天",
        before_value=before_value,
        after_value=f"expire_time: {vip.expire_time}",
    )
    
    return success()


@admin_router.post("/admin/api/vip/update-expire")
async def vip_update_expire(
    request: Request,
    vip_id: int = Form(...),
    expire_time: str = Form(...),
    db: Session = Depends(get_db)
):
    """
    手动修改到期时间
    """
    # 检查管理员是否登录
    if not check_admin_login(request):
        return error(3001, "未登录")
    
    # 查询会员
    vip = db.query(UserVip).filter(UserVip.id == vip_id).first()
    
    if not vip:
        return error(3001, "会员记录不存在")
    
    # 记录修改前数据
    before_value = f"expire_time: {vip.expire_time}"
    
    # 更新到期时间
    from datetime import datetime
    try:
        new_expire_time = datetime.strptime(expire_time, "%Y-%m-%d %H:%M:%S")
    except ValueError:
        return error(3001, "时间格式错误，应为 YYYY-MM-DD HH:MM:SS")
    
    vip.expire_time = new_expire_time
    vip.updated_at = get_current_datetime()
    
    db.commit()
    
    # 添加操作审计日志
    add_admin_oper_log(
        db=db,
        admin_username=request.session.get("admin_username", ""),
        oper_ip=get_client_ip(request),
        oper_type="编辑",
        oper_content=f"修改到期时间: {vip.user_id}",
        before_value=before_value,
        after_value=f"expire_time: {vip.expire_time}",
    )
    
    return success()
