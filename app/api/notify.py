"""
对外开放 API：支付回调接口
"""
from typing import Any, Dict

from fastapi import APIRouter, Request, Header, Depends
from sqlalchemy.orm import Session

from app.models import get_db
from app.models.order import Order
from app.models.pay_config import PayConfig
from app.core.response import success, error
from app.core.aes import aes_decrypt
from app.service.order_service import get_order_by_no, update_order_paid
from app.service.vip_service import add_vip
from app.service.log_service import add_pay_log
from app.pay.wechat import WeChatPayClient
from app.pay.alipay import AliPayClient

api_router = APIRouter()


@api_router.post("/pay/notify/wechat")
async def wechat_notify(
    request: Request,
    db: Session = Depends(get_db)
):
    """
    微信支付回调接口
    
    执行：IP 白名单校验、官方签名验签、订单幂等判断
    """
    # 获取请求头
    headers = dict(request.headers)
    
    # 获取请求体
    body = await request.body()
    body_str = body.decode("utf-8")
    
    # 获取客户端 IP
    client_ip = get_client_ip(request)
    
    # 1. IP 白名单校验
    # 从数据库获取微信支付配置
    pay_config = db.query(PayConfig).filter(
        PayConfig.pay_code == "wechat",
        PayConfig.status == 1
    ).first()
    
    if not pay_config:
        return "fail"
    
    # 解密配置
    config_json = aes_decrypt(pay_config.config)
    import json
    config = json.loads(config_json)
    
    # 创建微信支付客户端
    client = WeChatPayClient(config)
    
    # 验证 IP 白名单
    if not client.verify_callback_ip(client_ip):
        add_pay_log(db, "", f"微信支付回调 IP 不在白名单: {client_ip}")
        return client.generate_response(False, "非官方支付回调IP")
    
    # 2. 官方签名验签
    verified, data = client.verify_callback(headers, body_str)
    
    if not verified:
        error_code = data.get("code", 4001)
        error_msg = data.get("msg", "支付回调官方签名验签失败")
        add_pay_log(db, "", f"微信支付回调验签失败: {error_msg}")
        return client.generate_response(False, error_msg)
    
    # 3. 获取订单号
    order_no = data.get("out_trade_no", "")
    trade_no = data.get("transaction_id", "")
    
    if not order_no:
        add_pay_log(db, "", "微信支付回调订单号为空")
        return client.generate_response(False, "订单号为空")
    
    # 4. 订单幂等判断
    need_process, existing_trade_no = client.check_idempotence(order_no)
    
    if not need_process:
        # 订单已处理，直接返回成功
        add_pay_log(db, order_no, f"微信支付回调订单已处理（幂等）: {order_no}")
        return client.generate_response(True)
    
    # 5. 更新订单状态
    success, msg = update_order_paid(db, order_no, trade_no)
    
    if not success:
        add_pay_log(db, order_no, f"微信支付回调更新订单失败: {msg}")
        return client.generate_response(False, msg)
    
    # 6. 更新会员时长
    order = get_order_by_no(db, order_no)
    if order:
        # 获取套餐天数
        from app.models.plan import Plan
        plan = db.query(Plan).filter(Plan.id == order.plan_id).first()
        if plan:
            add_vip(db, order.app_id, order.user_id, plan.days)
            add_pay_log(db, order_no, f"微信支付回调会员已添加: {order.user_id}, 天数: {plan.days}")
    
    # 7. 标记订单为已处理（幂等）
    client.mark_order_paid(order_no, trade_no)
    
    # 8. 返回成功响应
    add_pay_log(db, order_no, f"微信支付回调处理成功: {order_no}")
    return client.generate_response(True)


@api_router.post("/pay/notify/alipay")
async def alipay_notify(
    request: Request,
    db: Session = Depends(get_db)
):
    """
    支付宝支付回调接口
    
    执行：IP 白名单校验、官方签名验签、订单幂等判断
    """
    # 获取请求数据
    form_data = await request.form()
    request_data = dict(form_data)
    
    # 获取客户端 IP
    client_ip = get_client_ip(request)
    
    # 1. IP 白名单校验
    # 从数据库获取支付宝配置
    pay_config = db.query(PayConfig).filter(
        PayConfig.pay_code == "alipay",
        PayConfig.status == 1
    ).first()
    
    if not pay_config:
        return "fail"
    
    # 解密配置
    config_json = aes_decrypt(pay_config.config)
    import json
    config = json.loads(config_json)
    
    # 创建支付宝支付客户端
    client = AliPayClient(config)
    
    # 验证 IP 白名单
    if not client.verify_callback_ip(client_ip):
        add_pay_log(db, "", f"支付宝回调 IP 不在白名单: {client_ip}")
        return client.generate_response(False, "非官方支付回调IP")
    
    # 2. 官方签名验签
    verified, data = client.verify_callback(request_data)
    
    if not verified:
        error_code = data.get("code", 4001)
        error_msg = data.get("msg", "支付回调官方签名验签失败")
        add_pay_log(db, "", f"支付宝回调验签失败: {error_msg}")
        return client.generate_response(False, error_msg)
    
    # 3. 获取订单号
    order_no = data.get("out_trade_no", "")
    trade_no = data.get("trade_no", "")
    
    if not order_no:
        add_pay_log(db, "", "支付宝回调订单号为空")
        return client.generate_response(False, "订单号为空")
    
    # 4. 订单幂等判断
    need_process, existing_trade_no = client.check_idempotence(order_no)
    
    if not need_process:
        # 订单已处理，直接返回成功
        add_pay_log(db, order_no, f"支付宝回调订单已处理（幂等）: {order_no}")
        return client.generate_response(True)
    
    # 5. 更新订单状态
    success, msg = update_order_paid(db, order_no, trade_no)
    
    if not success:
        add_pay_log(db, order_no, f"支付宝回调更新订单失败: {msg}")
        return client.generate_response(False, msg)
    
    # 6. 更新会员时长
    order = get_order_by_no(db, order_no)
    if order:
        # 获取套餐天数
        from app.models.plan import Plan
        plan = db.query(Plan).filter(Plan.id == order.plan_id).first()
        if plan:
            add_vip(db, order.app_id, order.user_id, plan.days)
            add_pay_log(db, order_no, f"支付宝回调会员已添加: {order.user_id}, 天数: {plan.days}")
    
    # 7. 标记订单为已处理（幂等）
    client.mark_order_paid(order_no, trade_no)
    
    # 8. 返回成功响应
    add_pay_log(db, order_no, f"支付宝回调处理成功: {order_no}")
    return client.generate_response(True)
