"""
后台管理：系统设置接口
"""
from fastapi import APIRouter, Request, Form, Depends
from sqlalchemy.orm import Session

from app.models import get_db
from app.models.system import SystemConfig
from app.admin.login import check_admin_login
from app.core.response import success, error
from app.core.utils import get_client_ip
from app.service.log_service import add_admin_oper_log

admin_router = APIRouter()


@admin_router.get("/admin/system")
async def system_page(request: Request, db: Session = Depends(get_db)):
    """
    系统设置页面
    """
    # 检查管理员是否登录
    if not check_admin_login(request):
        from starlette.responses import RedirectResponse
        return RedirectResponse(url="/admin/login", status_code=302)
    
    # 查询系统配置
    configs = {}
    config_keys = ["site_name", "site_copyright", "domain", "log_retention_days", "request_timeout", "api_limit_num"]
    
    for key in config_keys:
        config = db.query(SystemConfig).filter(SystemConfig.config_key == key).first()
        configs[key] = config.config_value if config else ""
    
    from fastapi.templating import Jinja2Templates
    templates = Jinja2Templates(directory="templates")
    
    return templates.TemplateResponse("admin/system.html", {
        "request": request,
        "configs": configs,
        "admin_username": request.session.get("admin_username", ""),
    })


@admin_router.post("/admin/api/system/save")
async def system_save(
    request: Request,
    site_name: str = Form(...),
    site_copyright: str = Form(...),
    domain: str = Form(...),
    log_retention_days: str = Form(...),
    request_timeout: str = Form(...),
    api_limit_num: str = Form(...),
    db: Session = Depends(get_db)
):
    """
    保存系统设置
    """
    # 检查管理员是否登录
    if not check_admin_login(request):
        return error(3001, "未登录")
    
    # 参数校验
    if not site_name or not domain:
        return error(3001, "网站名称、域名不能为空")
    
    # 保存配置
    config_data = {
        "site_name": site_name,
        "site_copyright": site_copyright,
        "domain": domain,
        "log_retention_days": log_retention_days,
        "request_timeout": request_timeout,
        "api_limit_num": api_limit_num,
    }
    
    for key, value in config_data.items():
        config = db.query(SystemConfig).filter(SystemConfig.config_key == key).first()
        
        if config:
            # 更新
            config.config_value = value
        else:
            # 新增
            new_config = SystemConfig(
                config_key=key,
                config_value=value,
            )
            db.add(new_config)
    
    db.commit()
    
    # 添加操作审计日志
    add_admin_oper_log(
        db=db,
        admin_username=request.session.get("admin_username", ""),
        oper_ip=get_client_ip(request),
        oper_type="编辑",
        oper_content="系统设置",
        after_value=str(config_data),
    )
    
    return success()
