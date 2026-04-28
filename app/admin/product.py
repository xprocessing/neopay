"""
后台管理：产品管理接口
"""
from typing import Any, Dict

from fastapi import APIRouter, Request, Form, Depends
from sqlalchemy.orm import Session

from app.models import get_db
from app.models.product import Product
from app.admin.login import check_admin_login
from app.core.response import success, error
from app.core.utils import get_client_ip, generate_order_no
from app.service.log_service import add_admin_oper_log

admin_router = APIRouter()


@admin_router.get("/admin/product")
async def product_page(request: Request, db: Session = Depends(get_db)):
    """
    产品管理页面
    """
    # 检查管理员是否登录
    if not check_admin_login(request):
        from starlette.responses import RedirectResponse
        return RedirectResponse(url="/admin/login", status_code=302)
    
    # 查询产品列表
    products = db.query(Product).order_by(Product.id.desc()).all()
    
    from fastapi.templating import Jinja2Templates
    templates = Jinja2Templates(directory="templates")
    
    return templates.TemplateResponse("admin/product.html", {
        "request": request,
        "products": products,
        "admin_username": request.session.get("admin_username", ""),
    })


@admin_router.post("/admin/api/product/add")
async def product_add(
    request: Request,
    name: str = Form(...),
    logo: str = Form(""),
    status: int = Form(1),
    db: Session = Depends(get_db)
):
    """
    新增产品
    """
    # 检查管理员是否登录
    if not check_admin_login(request):
        return error(3001, "未登录")
    
    # 参数校验
    if not name:
        return error(3001, "产品名称不能为空")
    
    # 生成 app_id 和 app_key
    import hashlib
    import time
    app_id = "app_" + hashlib.md5(f"{name}{time.time()}".encode("utf-8")).hexdigest()[:16]
    
    import secrets
    app_key = secrets.token_hex(32)
    
    # 创建产品
    new_product = Product(
        app_id=app_id,
        app_key=app_key,
        name=name,
        logo=logo,
        status=status,
    )
    
    db.add(new_product)
    db.commit()
    
    # 添加操作审计日志
    add_admin_oper_log(
        db=db,
        admin_username=request.session.get("admin_username", ""),
        oper_ip=get_client_ip(request),
        oper_type="新增",
        oper_content=f"新增产品: {name}",
        after_value=f"app_id: {app_id}, app_key: {app_key}",
    )
    
    return success({
        "id": new_product.id,
        "app_id": app_id,
        "app_key": app_key,
    })


@admin_router.post("/admin/api/product/edit")
async def product_edit(
    request: Request,
    product_id: int = Form(...),
    name: str = Form(...),
    logo: str = Form(""),
    status: int = Form(1),
    db: Session = Depends(get_db)
):
    """
    编辑产品
    """
    # 检查管理员是否登录
    if not check_admin_login(request):
        return error(3001, "未登录")
    
    # 参数校验
    if not name:
        return error(3001, "产品名称不能为空")
    
    # 查询产品
    product = db.query(Product).filter(Product.id == product_id).first()
    
    if not product:
        return error(3001, "产品不存在")
    
    # 记录修改前数据
    before_value = f"name: {product.name}, logo: {product.logo}, status: {product.status}"
    
    # 更新产品
    product.name = name
    product.logo = logo
    product.status = status
    product.updated_at = from_datetime_import_datetime_now()
    
    db.commit()
    
    # 添加操作审计日志
    add_admin_oper_log(
        db=db,
        admin_username=request.session.get("admin_username", ""),
        oper_ip=get_client_ip(request),
        oper_type="编辑",
        oper_content=f"编辑产品: {name}",
        before_value=before_value,
        after_value=f"name: {name}, logo: {logo}, status: {status}",
    )
    
    return success()


@admin_router.post("/admin/api/product/delete")
async def product_delete(
    request: Request,
    product_id: int = Form(...),
    db: Session = Depends(get_db)
):
    """
    删除产品
    """
    # 检查管理员是否登录
    if not check_admin_login(request):
        return error(3001, "未登录")
    
    # 查询产品
    product = db.query(Product).filter(Product.id == product_id).first()
    
    if not product:
        return error(3001, "产品不存在")
    
    # 记录删除前数据
    before_value = f"app_id: {product.app_id}, name: {product.name}"
    
    # 删除产品
    db.delete(product)
    db.commit()
    
    # 添加操作审计日志
    add_admin_oper_log(
        db=db,
        admin_username=request.session.get("admin_username", ""),
        oper_ip=get_client_ip(request),
        oper_type="删除",
        oper_content=f"删除产品: {product.name}",
        before_value=before_value,
    )
    
    return success()
