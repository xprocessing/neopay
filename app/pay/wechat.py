"""
微信支付 V3 封装模块
包含：IP 白名单校验、支付下单、回调验签、幂等处理
"""
import json
import time
from typing import Any, Dict, Optional, Tuple

from wechatpayv3 import WeChatPay, WeChatPayType
from wechatpayv3.exceptions import WeChatPayException

from app.core.utils import get_redis_client
from config import WECHAT_CALLBACK_IP_WHITELIST
from app.core.response import ERROR_CODES


class WeChatPayClient:
    """
    微信支付 V3 客户端封装
    
    功能：
    1. IP 白名单校验
    2. 统一下单（Native 支付，返回二维码链接）
    3. 回调通知验签
    4. 订单幂等处理
    """
    
    def __init__(self, config: Dict[str, Any]):
        """
        初始化微信支付客户端
        
        :param config: 微信支付配置字典，包含：
            - mchid: 微信商户号
            - api_v3_key: 微信V3密钥
            - private_key: 微信商户私钥完整内容
            - cert_serial_no: 商户证书序列号
            - notify_url: 回调通知地址
        """
        self.mchid = config.get("mchid", "")
        self.api_v3_key = config.get("api_v3_key", "")
        self.private_key = config.get("private_key", "")
        self.cert_serial_no = config.get("cert_serial_no", "")
        self.notify_url = config.get("notify_url", "")
        
        # 初始化微信支付 SDK 客户端
        self.client = WeChatPay(
            mchid=self.mchid,
            private_key=self.private_key,
            cert_serial_no=self.cert_serial_no,
            api_v3_key=self.api_v3_key,
            app_id="",  # 公众号/小程序 AppID（可选，Native 支付不需要）
            pay_type=WeChatPayType.NATIVE,
        )
    
    def verify_callback_ip(self, ip: str) -> bool:
        """
        验证回调请求 IP 是否在白名单内
        
        :param ip: 请求方 IP 地址
        :return: IP 是否合法
        """
        # 如果白名单为空，则不校验（开发环境）
        if not WECHAT_CALLBACK_IP_WHITELIST:
            return True
        
        # 简单 IP 匹配（生产环境建议使用 ipaddress 模块进行 CIDR 匹配）
        for allowed_ip in WECHAT_CALLBACK_IP_WHITELIST:
            if self._ip_in_network(ip, allowed_ip):
                return True
        
        return False
    
    def _ip_in_network(self, ip: str, network: str) -> bool:
        """
        检查 IP 是否在某网络内（支持 CIDR 格式）
        
        :param ip: IP 地址字符串
        :param network: 网络地址（CIDR 格式，如 101.226.103.0/25）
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
    
    def create_order(self, order_no: str, description: str, amount: int, attach: Optional[str] = None) -> Tuple[bool, str]:
        """
        创建微信支付订单（Native 支付，返回二维码链接）
        
        :param order_no: 商户订单号
        :param description: 商品描述
        :param amount: 订单金额（分）
        :param attach: 附加数据（可选）
        :return: (是否成功, 二维码链接或错误信息)
        """
        try:
            # 调用微信支付 API 创建订单
            result = self.client.pay(
                description=description,
                out_trade_no=order_no,
                amount=amount,
                notify_url=self.notify_url,
                attach=attach or "",
            )
            
            # 获取二维码链接
            if result and "code_url" in result:
                return True, result["code_url"]
            else:
                return False, "创建订单失败：未获取到支付二维码"
        
        except WeChatPayException as e:
            return False, f"微信支付异常：{str(e)}"
        except Exception as e:
            return False, f"创建订单失败：{str(e)}"
    
    def verify_callback(self, headers: Dict[str, str], body: str) -> Tuple[bool, Dict[str, Any]]:
        """
        验证微信支付回调通知
        
        :param headers: 回调请求头
        :param body: 回调请求体（原始字符串）
        :return: (是否验证通过, 回调数据字典)
        """
        try:
            # 验证签名
            verified = self.client.verify_signature(
                headers=headers,
                body=body,
            )
            
            if not verified:
                return False, {"code": 4001, "msg": "支付回调官方签名验签失败"}
            
            # 解析回调数据
            data = json.loads(body)
            return True, data
        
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
        
        # Redis key：neopay:wechat:order:{order_no}
        key = f"neopay:wechat:order:{order_no}"
        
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
        
        # Redis key：neopay:wechat:order:{order_no}
        key = f"neopay:wechat:order:{order_no}"
        
        # 设置订单状态为已支付，过期时间 24 小时
        redis_client.set(key, "PAID", ex=86400)
        redis_client.set(f"{key}:trade_no", trade_no, ex=86400)
    
    def generate_response(self, success: bool, error_msg: str = "") -> str:
        """
        生成微信支付回调响应 XML
        
        :param success: 是否处理成功
        :param error_msg: 错误信息
        :return: XML 响应字符串
        """
        if success:
            return """
            <xml>
                <return_code><![CDATA[SUCCESS]]></return_code>
                <return_msg><![CDATA[OK]]></return_msg>
            </xml>
            """
        else:
            return f"""
            <xml>
                <return_code><![CDATA[FAIL]]></return_code>
                <return_msg><![CDATA[{error_msg}]]></return_msg>
            </xml>
            """
