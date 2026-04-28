"""
支付宝支付封装模块
包含：IP 白名单校验、支付下单、回调验签、幂等处理
"""
import json
from typing import Any, Dict, Optional, Tuple

from alipay import AliPay, AliPayException
from alipay.compat import urlparse, parse_qs

from app.core.utils import get_redis_client
from config import ALIPAY_CALLBACK_IP_WHITELIST
from app.core.response import ERROR_CODES


class AliPayClient:
    """
    支付宝支付客户端封装
    
    功能：
    1. IP 白名单校验
    2. 统一下单（手机网站支付 / PC 网站支付，返回支付跳转 URL）
    3. 回调通知验签
    4. 订单幂等处理
    """
    
    def __init__(self, config: Dict[str, Any]):
        """
        初始化支付宝支付客户端
        
        :param config: 支付宝配置字典，包含：
            - app_id: 支付宝应用 APPID
            - private_key: 支付宝应用私钥
            - alipay_public_key: 支付宝平台公钥
            - notify_url: 回调通知地址
            - return_url: 同步返回地址（可选）
        """
        self.app_id = config.get("app_id", "")
        self.private_key = config.get("private_key", "")
        self.alipay_public_key = config.get("alipay_public_key", "")
        self.notify_url = config.get("notify_url", "")
        self.return_url = config.get("return_url", "")
        
        # 初始化支付宝 SDK 客户端
        self.client = AliPay(
            appid=self.app_id,
            app_notify_url=self.notify_url,
            app_private_key_string=self.private_key,
            alipay_public_key_string=self.alipay_public_key,
            sign_type="RSA2",  # 使用 RSA2 签名算法
            debug=False,        # 生产环境使用正式环境
        )
    
    def verify_callback_ip(self, ip: str) -> bool:
        """
        验证回调请求 IP 是否在白名单内
        
        :param ip: 请求方 IP 地址
        :return: IP 是否合法
        """
        # 如果白名单为空，则不校验（开发环境）
        if not ALIPAY_CALLBACK_IP_WHITELIST:
            return True
        
        # 简单 IP 匹配（生产环境建议使用 ipaddress 模块进行 CIDR 匹配）
        for allowed_ip in ALIPAY_CALLBACK_IP_WHITELIST:
            if self._ip_in_network(ip, allowed_ip):
                return True
        
        return False
    
    def _ip_in_network(self, ip: str, network: str) -> bool:
        """
        检查 IP 是否在某网络内（支持 CIDR 格式）
        
        :param ip: IP 地址字符串
        :param network: 网络地址（CIDR 格式，如 110.75.231.0/24）
        :return: 是否在内
        """
        try:
            import ipaddress
            return ipaddress.ip_address(ip) in ipaddress.ip_network(network, strict=False)
        except ImportError:
            # 如果 ipaddress 模块不可用，使用简单字符串匹配
            if "/" in network:
                network = network.split("/")[0]
            return ip == network or ip.startswith(network.split(".")[:3].join("."))
        except ValueError:
            return False
    
    def create_order(self, order_no: str, subject: str, total_amount: float, return_url: Optional[str] = None) -> Tuple[bool, str]:
        """
        创建支付宝支付订单（返回支付跳转 URL）
        
        :param order_no: 商户订单号
        :param subject: 订单标题
        :param total_amount: 订单金额（元）
        :param return_url: 同步返回地址（可选，覆盖默认配置）
        :return: (是否成功, 支付跳转 URL 或错误信息)
        """
        try:
            # 调用支付宝 API 创建订单（手机网站支付）
            result = self.client.api_alipay_trade_wap_pAY(
                out_trade_no=order_no,
                total_amount=str(total_amount),
                subject=subject,
                return_url=return_url or self.return_url,
                notify_url=self.notify_url,
            )
            
            # 构建支付跳转 URL
            if result:
                pay_url = result if isinstance(result, str) else result.get("pay_url", "")
                if pay_url:
                    return True, pay_url
                else:
                    return False, "创建订单失败：未获取到支付链接"
            else:
                return False, "创建订单失败：支付宝返回为空"
        
        except AliPayException as e:
            return False, f"支付宝支付异常：{str(e)}"
        except Exception as e:
            return False, f"创建订单失败：{str(e)}"
    
    def verify_callback(self, request_data: Dict[str, Any]) -> Tuple[bool, Dict[str, Any]]:
        """
        验证支付宝支付回调通知
        
        :param request_data: 回调请求数据（字典格式）
        :return: (是否验证通过, 回调数据字典)
        """
        try:
            # 验证签名
            signature = request_data.pop("sign", "")
            signature_type = request_data.pop("sign_type", "RSA2")
            
            verified = self.client.verify_sign(
                data=request_data,
                sign=signature,
                sign_type=signature_type,
            )
            
            # 将签名参数放回原字典
            request_data["sign"] = signature
            request_data["sign_type"] = signature_type
            
            if not verified:
                return False, {"code": 4001, "msg": "支付回调官方签名验签失败"}
            
            return True, request_data
        
        except Exception as e:
            return False, {"code": 4001, "msg": f"支付回调官方签名验签失败：{str(e)}"}
    
    def check_idempotence(self, order_no: str) -> Tuple[bool, Optional[str]]:
        """
        检查订单幂等性
        
        如果订单已支付，则直接返回成功，不重复执行业务
        
        :param order_no: 平台订单号
        :return: (是否需要处理, 支付平台交易号)
        """
        redis_client = get_redis_client()
        if redis_client is None:
            # Redis 不可用时不检查幂等（降级处理）
            return True, None
        
        # Redis key：neopay:alipay:order:{order_no}
        key = f"neopay:alipay:order:{order_no}"
        
        # 获取订单状态
        status = redis_client.get(key)
        
        if status == "PAID":
            # 订单已支付，获取交易号
            trade_no = redis_client.get(f"{key}:trade_no")
            return False, trade_no
        
        return True, None
    
    def mark_order_paid(self, order_no: str, trade_no: str) -> None:
        """
        标记订单为已支付（幂等处理）
        
        :param order_no: 平台订单号
        :param trade_no: 支付平台交易号
        """
        redis_client = get_redis_client()
        if redis_client is None:
            return
        
        # Redis key：neopay:alipay:order:{order_no}
        key = f"neopay:alipay:order:{order_no}"
        
        # 设置订单状态为已支付，过期时间 24 小时
        redis_client.set(key, "PAID", ex=86400)
        redis_client.set(f"{key}:trade_no", trade_no, ex=86400)
    
    def generate_response(self, success: bool, error_msg: str = "") -> str:
        """
        生成支付宝支付回调响应
        
        :param success: 是否处理成功
        :param error_msg: 错误信息
        :return: 响应字符串（success 或 fail）
        """
        if success:
            return "success"
        else:
            return "fail"
