"""
后台管理：支付配置接口
"""
from fastapi import APIRouter, Request, Form, Depends
from sqlalchemy.orm import Session

from app.models import get_db
from app.models.pay_config import PayConfig
from app.admin.login import check_admin_login
from app.core.response import success, error
from app.core.utils import get_client_ip
from app.core.aes import aes_encrypt
from app.service.log_service import add_admin_oper_log

admin_router = APIRouter()


@admin_router.get("/admin/pay-config")
async def pay_config_page(request: Request, db: Session = Depends(get_db)):
    """
    支付配置页面
    """
    # 检查管理员是否登录
    if not check_admin_login(request):
        from starlette.responses import RedirectResponse
        return RedirectResponse(url="/admin/login", status_code=302)
    
    # 查询支付配置
    wechat_config = db.query(PayConfig).filter(PayConfig.pay_code == "wechat").first()
    alipay_config = db.query(PayConfig).filter(PayConfig.pay_code == "alipay").first()
    
    from fastapi.templating import Jinja2Templates
    templates = Jinja2Templates(directory="templates")
    
    return templates.TemplateResponse("admin/pay_config.html", {
        "request": request,
        "wechat_config": wechat_config,
        "alipay_config": alipay_config,
        "admin_username": request.session.get("admin_username", ""),
    })


@admin_router.post("/admin/api/pay-config/save")
async def pay_config_save(
    request: Request,
    pay_code: str = Form(...),
    config_json: str = Form(...),
    status: int = Form(1),
    db: Session = Depends(get_db)
):
    """
    保存支付配置（自动 AES-256 加密入库）
    """
    # 检查管理员是否登录
    if not check_admin_login(request):
        return error(3001, "未登录")
    
    # 参数校验
    if pay_code not in ["wechat", "alipay"]:
        return error(3001, "支付渠道不支持")
    
    if not config_json:
        return error(3001, "配置内容不能为空")
    
    # 验证 JSON 格式
    import json
    try:
        json.loads(config_json)
    except json.JSONDecodeError:
        return error(3001, "配置内容必须是有效的 JSON 格式")
    
    # AES-256 加密配置
    encrypted_config = aes_encrypt(config_json)
    
    # 查询是否已存在配置
    pay_config = db.query(PayConfig).filter(PayConfig.pay_code == pay_code).first()
    
    if pay_config:
        # 更新配置
        before_value = f"status: {pay_config.status}"
        pay_config.config = encrypted_config
        pay_config.status = status
        pay_config.updated_at = from_datetime_import_datetime_now()
        after_value = f"status: {status}"
    else:
        # 新增配置
        pay_config = PayConfig(
            pay_code=pay_code,
            config=encrypted_config,
            status=status,
        )
        db.add(pay_config)
        before_value = ""
        after_value = f"pay_code: {pay_code}, status: {status}"
    
    db.commit()
    
    # 添加操作审计日志
    add_admin_oper_log(
        db=db,
        admin_username=request.session.get("admin_username", ""),
        oper_ip=get_client_ip(request),
        oper_type="编辑",
        oper_content=f"支付配置: {pay_code}",
        before_value=before_value,
        after_value=after_value,
    )
    
    return success()
