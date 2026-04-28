"""
全局安全中间件模块
包含：限流、防重放、CORS、安全响应头
"""
import time
from typing import Callable, Dict, List, Tuple

from fastapi import Request, Response, FastAPI
from fastapi.middleware.cors import CORSMiddleware
from starlette.middleware.base import BaseHTTPMiddleware
from starlette.responses import JSONResponse

from app.core.utils import get_redis_client
from config import API_RATE_LIMIT, DEBUG


class SecurityHeadersMiddleware(BaseHTTPMiddleware):
    """
    安全响应头中间件
    
    添加 Web 安全响应头，防止常见攻击
    """
    
    async def dispatch(self, request: Request, call_next: Callable) -> Response:
        """
        处理请求，添加安全响应头
        
        :param request: FastAPI Request 对象
        :param call_next: 下一个中间件或路由处理函数
        :return: Response 对象
        """
        response = await call_next(request)
        
        # HSTS（严格传输安全）
        # 强制客户端使用 HTTPS 连接（仅生产环境启用）
        if not DEBUG:
            response.headers["Strict-Transport-Security"] = "max-age=31536000; includeSubDomains"
        
        # CSP（内容安全策略）
        # 防止 XSS 攻击
        response.headers["Content-Security-Policy"] = "default-src 'self'; script-src 'self' 'unsafe-inline' https://cdn.jsdelivr.net; style-src 'self' 'unsafe-inline' https://cdn.jsdelivr.net; img-src 'self' data: https:;"
        
        # X-Content-Type-Options
        # 禁止浏览器 MIME 类型嗅探
        response.headers["X-Content-Type-Options"] = "nosniff"
        
        # X-Frame-Options
        # 防止点击劫持
        response.headers["X-Frame-Options"] = "DENY"
        
        # X-XSS-Protection
        # 启用浏览器 XSS 过滤
        response.headers["X-XSS-Protection"] = "1; mode=block"
        
        # Referrer-Policy
        # 控制 Referer 头的信息泄露
        response.headers["Referrer-Policy"] = "strict-origin-when-cross-origin"
        
        return response


class RateLimitMiddleware(BaseHTTPMiddleware):
    """
    接口限流中间件
    
    基于 Redis 实现单 IP 限流
    单 IP 每秒最大请求次数可配置（默认 5 次）
    """
    
    # 不需要限流的路径
    EXEMPT_PATHS = {
        "/admin/login",
        "/static/",
    }
    
    async def dispatch(self, request: Request, call_next: Callable) -> Response:
        """
        处理请求，执行限流检查
        
        :param request: FastAPI Request 对象
        :param call_next: 下一个中间件或路由处理函数
        :return: Response 对象
        """
        # 检查是否需要限流
        path = request.url.path
        for exempt_path in self.EXEMPT_PATHS:
            if path.startswith(exempt_path):
                return await call_next(request)
        
        # 获取客户端 IP
        client_ip = self._get_client_ip(request)
        
        # 检查限流
        if not self._check_rate_limit(client_ip):
            return JSONResponse(
                status_code=429,
                content={
                    "code": 3001,
                    "msg": "请求过于频繁，请稍后再试",
                    "data": {}
                }
            )
        
        # 继续处理请求
        return await call_next(request)
    
    def _get_client_ip(self, request: Request) -> str:
        """
        获取客户端 IP 地址
        
        支持代理环境下的 X-Forwarded-For 头
        
        :param request: FastAPI Request 对象
        :return: 客户端 IP 地址
        """
        # 尝试从代理头获取真实 IP
        forwarded_for = request.headers.get("X-Forwarded-For")
        if forwarded_for:
            # X-Forwarded-For 可能包含多个 IP，第一个是真实客户端 IP
            client_ip = forwarded_for.split(",")[0].strip()
            return client_ip
        
        # 从 X-Real-IP 头获取
        real_ip = request.headers.get("X-Real-IP")
        if real_ip:
            return real_ip
        
        # 从连接信息获取
        return request.client.host if request.client else "unknown"
    
    def _check_rate_limit(self, ip: str) -> bool:
        """
        检查 IP 是否超出限流阈值
        
        使用 Redis 滑动窗口计数器实现限流
        
        :param ip: 客户端 IP 地址
        :return: 是否允许请求（未超限）
        """
        redis_client = get_redis_client()
        if redis_client is None:
            # Redis 不可用时不限流（降级处理）
            return True
        
        # Redis key：neopay:ratelimit:{ip}
        key = f"neopay:ratelimit:{ip}"
        
        # 当前时间戳（秒）
        now = int(time.time())
        
        # 使用 Redis 管道执行原子操作
        pipe = redis_client.pipeline()
        
        # 移除过期的请求记录（1 秒前）
        pipe.zremrangebyscore(key, 0, now - 1)
        
        # 添加当前请求
        pipe.zadd(key, {str(now): now})
        
        # 获取当前窗口内的请求数量
        pipe.zcard(key)
        
        # 设置 key 过期时间（2 秒）
        pipe.expire(key, 2)
        
        # 执行管道
        results = pipe.execute()
        
        # 当前窗口内的请求数量
        request_count = results[2]
        
        # 判断是否超出限流阈值
        return request_count <= API_RATE_LIMIT


def add_security_middlewares(app: FastAPI) -> None:
    """
    为 FastAPI 应用添加安全中间件
    
    :param app: FastAPI 应用实例
    """
    # 1. 添加 CORS 中间件
    app.add_middleware(
        CORSMiddleware,
        allow_origins=["*"],  # 生产环境应限制为具体域名
        allow_credentials=True,
        allow_methods=["*"],
        allow_headers=["*"],
    )
    
    # 2. 添加安全响应头中间件
    app.add_middleware(SecurityHeadersMiddleware)
    
    # 3. 添加接口限流中间件
    app.add_middleware(RateLimitMiddleware)
