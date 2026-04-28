"""
后台管理：登录接口
"""
from typing import Any, Dict

from fastapi import APIRouter, Request, Form, Depends, HTTPException
from sqlalchemy.orm import Session
from starlette.responses import RedirectResponse

from app.models import get_db
from app.models.admin import Admin
from app.core.response import success, error
from app.core.utils import get_client_ip, verify_password_strength
from app.service.log_service import add_admin_oper_log

admin_router = APIRouter()


@admin_router.get("/admin/login")
async def login_page(request: Request):
    """
    登录页面
    """
    from fastapi.templating import Jinja2Templates
    templates = Jinja2Templates(directory="templates")
    
    # 生成 CSRF Token
    csrf_token = generate_csrf_token()
    request.session["csrf_token"] = csrf_token
    
    return templates.TemplateResponse("admin/login.html", {
        "request": request,
        "csrf_token": csrf_token,
    })


@admin_router.post("/admin/login")
async def login(
    request: Request,
    username: str = Form(...),
    password: str = Form(...),
    db: Session = Depends(get_db)
):
    """
    登录接口
    
    :param username: 管理员账号
    :param password: 密码
    :return: 登录结果
    """
    # 1. 参数校验
    if not username or not password:
        return error(3001, "用户名和密码不能为空")
    
    # 2. 查询管理员
    admin = db.query(Admin).filter(Admin.username == username).first()
    
    if not admin:
        return error(3001, "用户名或密码错误")
    
    # 3. 验证密码（使用 bcrypt 验证）
    import bcrypt
    if not bcrypt.checkpw(password.encode("utf-8"), admin.password.encode("utf-8")):
        return error(3001, "用户名或密码错误")
    
    # 4. 登录成功，设置 session
    request.session["admin_id"] = admin.id
    request.session["admin_username"] = admin.username
    
    # 5. 更新最后登录信息
    admin.last_login_ip = get_client_ip(request)
    admin.last_login_time = datetime.now()
    db.commit()
    
    # 6. 添加操作审计日志
    add_admin_oper_log(
        db=db,
        admin_username=admin.username,
        oper_ip=get_client_ip(request),
        oper_type="登录",
        oper_content=f"管理员 {admin.username} 登录系统",
    )
    
    # 7. 返回成功响应
    return success({
        "username": admin.username,
        "last_login_time": admin.last_login_time.strftime("%Y-%m-%d %H:%M:%S") if admin.last_login_time else "",
    })


@admin_router.get("/admin/logout")
async def logout(request: Request):
    """
    登出接口
    
    :return: 重定向到登录页面
    """
    # 清除 session
    request.session.clear()
    
    # 重定向到登录页面
    return RedirectResponse(url="/admin/login", status_code=302)


# 辅助函数：检查管理员是否登录
def check_admin_login(request: Request) -> bool:
    """
    检查管理员是否登录
    
    :param request: FastAPI Request 对象
    :return: 是否登录
    """
    return request.session.get("admin_id") is not None


# 辅助函数：获取当前登录管理员
def get_current_admin(request: Request, db: Session) -> Any:
    """
    获取当前登录管理员
    
    :param request: FastAPI Request 对象
    :param db: 数据库 Session
    :return: Admin 对象或 None
    """
    admin_id = request.session.get("admin_id")
    if not admin_id:
        return None
    
    return db.query(Admin).filter(Admin.id == admin_id).first()
