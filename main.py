"""
NeoPay 项目入口文件
包含：路由注册、中间件挂载、定时任务启动、应用启动配置
"""
import sys
import os
import uvicorn
from fastapi import FastAPI, Request
from fastapi.responses import RedirectResponse
from fastapi.staticfiles import StaticFiles
from fastapi.templating import Jinja2Templates

# 添加项目根目录到 sys.path
sys.path.append(os.path.dirname(os.path.abspath(__file__)))

# 导入配置
from config import DEBUG, PORT

# 创建 FastAPI 应用
app = FastAPI(
    title="NeoPay 付费中台 API",
    description="开源、通用、零代码快速接入多产品付费中台",
    version="1.0.0",
    debug=DEBUG,
)

# 挂载静态文件
app.mount("/static", StaticFiles(directory="static"), name="static")

# 配置模板目录
templates = Jinja2Templates(directory="templates")

# 添加安全中间件
from app.core.middleware import add_security_middlewares
add_security_middlewares(app)

# 导入并注册路由
from app.api.plan import api_router as api_plan_router
from app.api.user import api_router as api_user_router
from app.api.order import api_router as api_order_router
from app.api.notify import api_router as api_notify_router

from app.admin.login import admin_router as admin_login_router
from app.admin.dashboard import admin_router as admin_dashboard_router
from app.admin.product import admin_router as admin_product_router
from app.admin.plan import admin_router as admin_plan_router
from app.admin.order import admin_router as admin_order_router
from app.admin.vip import admin_router as admin_vip_router
from app.admin.pay import admin_router as admin_pay_router
from app.admin.system import admin_router as admin_system_router

# 注册对外开放 API 路由
app.include_router(api_plan_router, prefix="/api")
app.include_router(api_user_router, prefix="/api")
app.include_router(api_order_router, prefix="/api")
app.include_router(api_notify_router, prefix="/api")

# 注册后台管理路由
app.include_router(admin_login_router)
app.include_router(admin_dashboard_router)
app.include_router(admin_product_router)
app.include_router(admin_plan_router)
app.include_router(admin_order_router)
app.include_router(admin_vip_router)
app.include_router(admin_pay_router)
app.include_router(admin_system_router)

# 支付页面路由
@app.get("/pay/{order_no}")
async def pay_page(request: Request, order_no: str):
    """
    统一支付页面
    """
    from app.models import SessionLocal
    from app.models.order import Order
    from app.models.plan import Plan
    from app.core.response import ERROR_CODES
    
    db = SessionLocal()
    try:
        # 查询订单
        order = db.query(Order).filter(Order.order_no == order_no).first()
        
        if not order:
            return templates.TemplateResponse("error.html", {
                "request": request,
                "error": "订单不存在"
            })
        
        # 查询套餐
        plan = db.query(Plan).filter(Plan.id == order.plan_id).first()
        
        if not plan:
            return templates.TemplateResponse("error.html", {
                "request": request,
                "error": "套餐不存在"
            })
        
        # 从系统配置获取网站名称
        from app.models.system import SystemConfig
        site_name_config = db.query(SystemConfig).filter(SystemConfig.config_key == "site_name").first()
        site_name = site_name_config.config_value if site_name_config else "NeoPay"
        
        return templates.TemplateResponse("pay.html", {
            "request": request,
            "order_no": order_no,
            "product_name": "",
            "plan_name": plan.name if plan else "",
            "amount": float(order.amount),
            "site_name": site_name,
        })
    finally:
        db.close()

# 首页重定向到后台登录页
@app.get("/")
async def index():
    return RedirectResponse(url="/admin/login")

# 启动定时任务
from scheduler import start_scheduler

@app.on_event("startup")
async def startup_event():
    """
    应用启动事件
    """
    # 创建数据库表
    from app.models import create_tables
    create_tables()
    
    # 启动定时任务
    start_scheduler()
    
    print("NeoPay 应用启动完成")

@app.on_event("shutdown")
async def shutdown_event():
    """
    应用关闭事件
    """
    # 关闭定时任务
    from scheduler import stop_scheduler
    stop_scheduler()
    
    print("NeoPay 应用关闭完成")

if __name__ == "__main__":
    """
    启动应用
    """
    uvicorn.run(
        "main:app",
        host="0.0.0.0",
        port=PORT,
        reload=DEBUG,
    )
