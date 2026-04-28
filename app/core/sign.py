"""
安全签名算法模块
实现 API 签名生成和验证，含 nonce + 时间戳防重放机制
"""
import hashlib
import time
from typing import Dict, Any, Optional

from app.core.utils import get_redis_client
from config import SIGN_EXPIRE_SECONDS, NONCE_EXPIRE_SECONDS


def generate_sign(params: Dict[str, Any], app_key: str) -> str:
    """
    生成 API 请求签名
    
    签名生成逻辑：
    1. 剔除空值参数、剔除 sign 参数
    2. 参数按键名 ASCII 升序排序
    3. 拼接为 key1=value1&key2=value2 标准格式
    4. 尾部拼接 &app_key=xxx
    5. MD5 加密后转大写，生成最终 sign
    
    :param params: 请求参数字典
    :param app_key: 产品的 app_key
    :return: 大写 MD5 签名字符串
    """
    # 1. 剔除空值参数和 sign 参数
    filtered_params = {
        k: v for k, v in params.items()
        if v is not None and v != "" and k != "sign"
    }
    
    # 2. 参数按键名 ASCII 升序排序
    sorted_params = sorted(filtered_params.items(), key=lambda x: x[0])
    
    # 3. 拼接为 key1=value1&key2=value2 格式
    sign_str = "&".join([f"{k}={v}" for k, v in sorted_params])
    
    # 4. 尾部拼接 &app_key=xxx
    sign_str = sign_str + f"&app_key={app_key}"
    
    # 5. MD5 加密后转大写
    sign = hashlib.md5(sign_str.encode("utf-8")).hexdigest().upper()
    
    return sign


def verify_sign(params: Dict[str, Any], app_key: str) -> bool:
    """
    验证 API 请求签名
    
    :param params: 请求参数字典（包含 sign 参数）
    :param app_key: 产品的 app_key
    :return: 签名是否正确
    """
    if "sign" not in params:
        return False
    
    received_sign = params["sign"]
    expected_sign = generate_sign(params, app_key)
    
    return received_sign == expected_sign


def verify_timestamp(timestamp: Optional[str]) -> bool:
    """
    验证请求时间戳是否在允许误差范围内
    
    :param timestamp: 秒级时间戳字符串
    :return: 时间戳是否有效
    """
    if not timestamp or not timestamp.isdigit():
        return False
    
    current_time = int(time.time())
    request_time = int(timestamp)
    
    # 允许误差 ±30 秒
    return abs(current_time - request_time) <= SIGN_EXPIRE_SECONDS


def verify_nonce(nonce: Optional[str], timestamp: Optional[str]) -> bool:
    """
    验证 nonce 随机数是否已被使用（防重放）
    
    将 nonce + timestamp 作为 Redis key，30 秒过期
    
    :param nonce: 32 位随机字符串
    :param timestamp: 秒级时间戳
    :return: nonce 是否有效（未被使用）
    """
    if not nonce or len(nonce) != 32:
        return False
    
    redis_client = get_redis_client()
    if redis_client is None:
        # Redis 不可用时不校验 nonce（降级处理）
        return True
    
    # 使用 nonce + timestamp 作为 key
    key = f"neopay:nonce:{nonce}:{timestamp}"
    
    # 尝试设置 key，如果已存在则返回 False
    result = redis_client.set(key, "1", ex=NONCE_EXPIRE_SECONDS, nx=True)
    
    return result is True


def verify_request_sign(params: Dict[str, Any], app_key: str) -> Dict[str, Any]:
    """
    完整验证 API 请求：签名 + 时间戳 + nonce
    
    :param params: 请求参数字典
    :param app_key: 产品的 app_key
    :return: 验证结果字典，包含 code 和 msg
    """
    # 检查必需参数
    required_params = ["app_id", "timestamp", "nonce", "sign"]
    for param in required_params:
        if param not in params or not params[param]:
            return {"code": 3001, "msg": f"缺少必需参数: {param}"}
    
    # 验证时间戳
    if not verify_timestamp(params["timestamp"]):
        return {"code": 1002, "msg": "请求时间戳过期（超出±30秒误差）"}
    
    # 验证 nonce（防重放）
    if not verify_nonce(params["nonce"], params["timestamp"]):
        return {"code": 1003, "msg": "nonce随机数重复，防重放拦截"}
    
    # 验证签名
    if not verify_sign(params, app_key):
        return {"code": 1001, "msg": "签名校验失败"}
    
    return {"code": 0, "msg": "success"}
