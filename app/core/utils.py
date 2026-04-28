"""
通用工具函数模块
包含：参数校验、时间处理、Redis 客户端获取等
"""
import hashlib
import random
import string
import time
from datetime import datetime, timedelta
from typing import Any, Dict, List, Optional, Tuple

import redis
from sqlalchemy.orm import Session

from config import REDIS_HOST, REDIS_PORT, REDIS_DB, REDIS_PASSWORD


# ========== Redis 客户端 ==========
_redis_client = None


def get_redis_client() -> Optional[redis.Redis]:
    """
    获取 Redis 客户端实例（单例模式）
    
    :return: Redis 客户端实例，连接失败时返回 None
    """
    global _redis_client
    
    if _redis_client is not None:
        try:
            # 检查连接是否正常
            _redis_client.ping()
            return _redis_client
        except (redis.ConnectionError, redis.TimeoutError):
            _redis_client = None
    
    # 创建新的 Redis 连接
    try:
        _redis_client = redis.Redis(
            host=REDIS_HOST,
            port=REDIS_PORT,
            db=REDIS_DB,
            password=REDIS_PASSWORD,
            decode_responses=True,
            socket_connect_timeout=5,
            socket_timeout=5,
        )
        # 测试连接
        _redis_client.ping()
        return _redis_client
    except (redis.ConnectionError, redis.TimeoutError) as e:
        print(f"Redis 连接失败: {e}")
        return None


# ========== 时间处理工具 ==========

def get_current_timestamp() -> int:
    """
    获取当前秒级时间戳
    
    :return: 秒级时间戳
    """
    return int(time.time())


def get_current_datetime() -> datetime:
    """
    获取当前 datetime
    
    :return: 当前 datetime
    """
    return datetime.now()


def format_datetime(dt: datetime, fmt: str = "%Y-%m-%d %H:%M:%S") -> str:
    """
    格式化 datetime
    
    :param dt: datetime 对象
    :param fmt: 格式化字符串
    :return: 格式化后的时间字符串
    """
    return dt.strftime(fmt)


def parse_datetime(dt_str: str, fmt: str = "%Y-%m-%d %H:%M:%S") -> datetime:
    """
    解析时间字符串为 datetime
    
    :param dt_str: 时间字符串
    :param fmt: 格式化字符串
    :return: datetime 对象
    """
    return datetime.strptime(dt_str, fmt)


def add_days(dt: datetime, days: int) -> datetime:
    """
    为 datetime 添加天数
    
    :param dt: datetime 对象
    :param days: 要添加的天数
    :return: 新的 datetime 对象
    """
    return dt + timedelta(days=days)


# ========== 订单号生成工具 ==========

def generate_order_no() -> str:
    """
    生成唯一订单号
    
    规则：时间戳(14位) + 随机6位数字
    
    :return: 唯一订单号字符串
    """
    # 时间戳部分（14位）：YYYYMMDDHHMMSS
    timestamp_part = datetime.now().strftime("%Y%m%d%H%M%S")
    
    # 随机部分（6位数字）
    random_part = ''.join(random.choices(string.digits, k=6))
    
    return timestamp_part + random_part


# ========== 参数校验工具 ==========

def validate_required_params(params: Dict[str, Any], required: List[str]) -> Tuple[bool, str]:
    """
    校验必需参数
    
    :param params: 参数字典
    :param required: 必需参数名列表
    :return: (是否通过, 错误信息)
    """
    for param_name in required:
        if param_name not in params or params[param_name] is None or params[param_name] == "":
            return False, f"缺少必需参数: {param_name}"
    
    return True, ""


def validate_price(price) -> Tuple[bool, float]:
    """
    校验价格参数
    
    :param price: 价格值
    :return: (是否通过, 转换后的浮点数)
    """
    try:
        price_float = float(price)
        if price_float < 0:
            return False, 0.0
        return True, price_float
    except (ValueError, TypeError):
        return False, 0.0


def validate_days(days) -> Tuple[bool, int]:
    """
    校验天数参数
    
    :param days: 天数值
    :return: (是否通过, 转换后的整数)
    """
    try:
        days_int = int(days)
        if days_int < 0:
            return False, 0
        return True, days_int
    except (ValueError, TypeError):
        return False, 0


# ========== 字符串处理工具 ==========

def mask_sensitive_info(text: str, show_chars: int = 4, mask_char: str = "*") -> str:
    """
    脱敏处理敏感信息
    
    :param text: 原始文本
    :param show_chars: 显示的前后字符数
    :param mask_char: 脱敏字符
    :return: 脱敏后的文本
    """
    if not text or len(text) <= show_chars * 2:
        return mask_char * 8
    
    return text[:show_chars] + mask_char * 8 + text[-show_chars:]


def truncate_string(text: str, max_length: int = 255) -> str:
    """
    截断字符串
    
    :param text: 原始字符串
    :param max_length: 最大长度
    :return: 截断后的字符串
    """
    if not text:
        return ""
    
    if len(text) <= max_length:
        return text
    
    return text[:max_length]


# ========== 密码处理工具 ==========

def validate_password_strength(password: str) -> Tuple[bool, str]:
    """
    校验密码强度
    
    规则：≥8位，必须包含字母和数字
    
    :param password: 密码字符串
    :return: (是否通过, 错误信息)
    """
    if len(password) < 8:
        return False, "密码长度必须≥8位"
    
    has_letter = any(c.isalpha() for c in password)
    has_digit = any(c.isdigit() for c in password)
    
    if not has_letter or not has_digit:
        return False, "密码必须包含字母和数字"
    
    return True, ""
