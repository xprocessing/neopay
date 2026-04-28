"""
后台管理：仪表盘接口
"""
from fastapi import APIRouter, Request, Depends
from sqlalchemy.orm import Session

from app.models import get_db
from app.admin.login import check_admin_login
from app.service.stat_service import get_dashboard_stats, get_recent_orders
from fastapi.templating import Jinja2Templates

admin_router = APIRouter()
templates = Jinja2Templates(directory="templates")


@admin_router.get("/admin/dashboard")
async def dashboard_page(request: Request, db: Session = Depends(get_db)):
    """
    仪表盘页面
    """
    # 检查管理员是否登录
    if not check_admin_login(request):
        from starlette.responses import RedirectResponse
        return RedirectResponse(url="/admin/login", status_code=302)
    
    # 获取统计数据
    success, stats_data = get_dashboard_stats(db)
    
    # 获取近期订单
    success, recent_orders = get_recent_orders(db)
    
    return templates.TemplateResponse("admin/dashboard.html", {
        "request": request,
        "stats": stats_data.get("data", {}),
        "recent_orders": recent_orders.get("data", {}).get("orders", []),
        "admin_username": request.session.get("admin_username", ""),
    })


@admin_router.get("/admin/api/dashboard/stats")
async def dashboard_stats(request: Request, db: Session = Depends(get_db)):
    """
    获取仪表盘统计数据（API 接口）
    """
    # 检查管理员是否登录
    if not check_admin_login(request):
        from fastapi import HTTPException
        raise HTTPException(status_code=401, detail="未登录")
    
    # 获取统计数据
    success, result = get_dashboard_stats(db)
    
    return result


@admin_router.get("/admin/api/dashboard/recent-orders")
async def dashboard_recent_orders(request: Request, db: Session = Depends(get_db)):
    """
    获取近期订单列表（API 接口）
    """
    # 检查管理员是否登录
    if not check_admin_login(request):
        from fastapi import HTTPException
        raise HTTPException(status_code=401, detail="未登录")
    
    # 获取近期订单
    success, result = get_recent_orders(db)
    
    return result
