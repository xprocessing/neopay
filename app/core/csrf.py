"""
CSRF 防护工具模块
用于后台管理页面的 CSRF Token 生成和验证
"""
import secrets
from typing import Optional

from fastapi import Request, HTTPException
from starlette.middleware.base import BaseHTTPMiddleware
from starlette.requests import Request as StarletteRequest

from config import SECRET_KEY


def generate_csrf_token() -> str:
    """
    生成 CSRF Token
    
    :return: 32 字节随机十六进制字符串
    """
    return secrets.token_hex(32)


def verify_csrf_token(request: Request, session_token: str) -> bool:
    """
    验证 CSRF Token
    
    从请求中获取 CSRF Token（支持表单字段或请求头）
    与 session 中存储的 Token 进行比对
    
    :param request: FastAPI Request 对象
    :param session_token: session 中存储的 CSRF Token
    :return: Token 是否有效
    """
    if not session_token:
        return False
    
    # 从表单字段获取
    form_token = request.headers.get("X-CSRF-Token")
    if not form_token:
        form_token = request.cookies.get("csrf_token")
    
    if not form_token:
        return False
    
    # 常量时间比较，防止时序攻击
    return secrets.compare_digest(form_token, session_token)


class CSRFMiddleware(BaseHTTPMiddleware):
    """
    CSRF 防护中间件
    
    为所有状态变更请求（POST/PUT/DELETE/PATCH）验证 CSRF Token
    """
    
    # 不需要 CSRF 验证的路径（登录接口等）
    EXEMPT_PATHS = {
        "/admin/login",
        "/api/",
        "/api/plan/list",
        "/api/user/check",
        "/api/user/info",
        "/api/order/create",
        "/api/order/query",
        "/api/pay/notify/wechat",
        "/api/pay/notify/alipay",
    }
    
    async def dispatch(self, request: StarletteRequest, call_next):
        """
        处理请求，验证 CSRF Token
        
        :param request: Starlette Request 对象
        :param call_next: 下一个中间件或路由处理函数
        :return: Response 对象
        """
        # 检查是否需要 CSRF 验证
        if self._need_csrf_check(request):
            # 获取 session 中的 CSRF Token
            csrf_token = request.session.get("csrf_token")
            
            # 从请求中获取 CSRF Token
            request_csrf_token = request.headers.get("X-CSRF-Token")
            if not request_csrf_token:
                request_csrf_token = request.cookies.get("csrf_token")
            
            # 验证 Token
            if not csrf_token or not request_csrf_token:
                raise HTTPException(status_code=403, detail="CSRF Token 缺失")
            
            if not secrets.compare_digest(request_csrf_token, csrf_token):
                raise HTTPException(status_code=403, detail="CSRF Token 无效")
        
        # 继续处理请求
        response = await call_next(request)
        
        return response
    
    def _need_csrf_check(self, request: StarletteRequest) -> bool:
        """
        判断请求是否需要 CSRF 验证
        
        :param request: Starlette Request 对象
        :return: 是否需要验证
        """
        # 豁免路径
        path = request.url.path
        for exempt_path in self.EXEMPT_PATHS:
            if path.startswith(exempt_path):
                return False
        
        # 只验证状态变更请求
        return request.method in {"POST", "PUT", "DELETE", "PATCH"}
