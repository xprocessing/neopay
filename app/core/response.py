"""
统一响应格式和错误码封装模块
全局所有接口统一使用错误码，禁止自定义新增
"""
from typing import Any, Dict, Optional, Union
from fastapi.responses import JSONResponse


# ========== 全局统一错误码定义 ==========
# 禁止自定义新增，覆盖所有业务场景
ERROR_CODES = {
    0: "请求成功",
    1001: "签名校验失败",
    1002: "请求时间戳过期（超出±30秒误差）",
    1003: "nonce随机数重复，防重放拦截",
    1004: "产品不存在或已被禁用",
    2001: "订单不存在",
    2002: "订单已支付，禁止重复操作",
    3001: "请求参数校验失败、参数非法",
    4001: "支付回调官方签名验签失败",
    4002: "非官方支付回调IP，拦截请求",
    5000: "服务器内部异常",
    6001: "支付渠道未配置或已禁用",
}


def get_error_msg(code: int) -> str:
    """
    根据错误码获取错误信息
    
    :param code: 错误码
    :return: 错误信息
    """
    return ERROR_CODES.get(code, "未知错误")


def success(data: Optional[Any] = None, msg: str = "success") -> Dict[str, Any]:
    """
    成功响应
    
    :param data: 业务数据
    :param msg: 提示信息
    :return: 统一响应格式字典
    """
    response = {
        "code": 0,
        "msg": msg,
        "data": data if data is not None else {}
    }
    return response


def error(code: int, msg: Optional[str] = None, data: Optional[Any] = None) -> Dict[str, Any]:
    """
    错误响应
    
    :param code: 错误码
    :param msg: 自定义错误信息（可选，不提供则使用错误码对应的默认信息）
    :param data: 附加数据（可选）
    :return: 统一响应格式字典
    """
    response = {
        "code": code,
        "msg": msg if msg else get_error_msg(code),
        "data": data if data is not None else {}
    }
    return response


def json_response(data: Dict[str, Any], status_code: int = 200) -> JSONResponse:
    """
    创建 JSON 响应
    
    :param data: 响应数据字典
    :param status_code: HTTP 状态码
    :return: JSONResponse 对象
    """
    return JSONResponse(
        content=data,
        status_code=status_code,
        headers={
            "Content-Type": "application/json; charset=utf-8"
        }
    )


def success_response(data: Optional[Any] = None, msg: str = "success") -> JSONResponse:
    """
    成功响应（JSONResponse 版本）
    
    :param data: 业务数据
    :param msg: 提示信息
    :return: JSONResponse 对象
    """
    return json_response(success(data, msg))


def error_response(code: int, msg: Optional[str] = None, data: Optional[Any] = None) -> JSONResponse:
    """
    错误响应（JSONResponse 版本）
    
    :param code: 错误码
    :param msg: 自定义错误信息
    :param data: 附加数据
    :return: JSONResponse 对象
    """
    return json_response(error(code, msg, data))
