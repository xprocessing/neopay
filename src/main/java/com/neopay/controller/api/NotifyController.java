package com.neopay.controller.api;

import com.neopay.entity.SystemConfig;
import com.neopay.pay.AlipayService;
import com.neopay.pay.WechatPayService;
import com.neopay.repository.SystemConfigRepository;
import com.neopay.service.LogService;
import com.neopay.service.OrderService;
import com.neopay.util.IpUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * POST /api/pay/notify/wechat  - 微信支付回调
 * POST /api/pay/notify/alipay  - 支付宝支付回调
 *
 * 回调接口严格执行：IP白名单校验、官方签名验签、订单幂等判断
 */
@Slf4j
@RestController
@RequestMapping("/api/pay/notify")
@RequiredArgsConstructor
public class NotifyController {

    private final WechatPayService wechatPayService;
    private final AlipayService alipayService;
    private final OrderService orderService;
    private final LogService logService;
    private final SystemConfigRepository systemConfigRepository;

    // 开发环境默认值（仅本地调试使用）
    private static final String DEV_WECHAT_IPS = "127.0.0.1";
    private static final String DEV_ALIPAY_IPS = "127.0.0.1";

    /**
     * 微信支付回调
     */
    @PostMapping("/wechat")
    public void wechatNotify(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String ip = IpUtil.getClientIp(request);

        // IP白名单校验（从数据库动态加载，支持CIDR）
        String[] wechatIps = getWechatNotifyIps();
        if (!IpUtil.isIpAllowed(ip, wechatIps)) {
            log.warn("[微信回调] IP不在白名单: {}，白名单: {}", ip, String.join(",", wechatIps));
            response.getWriter().write(wechatPayService.failResponse());
            return;
        }

        String body = wechatPayService.parseNotifyBody(request);

        // 官方签名验签（微信V3 AEAD_AES_256_GCM 解密）
        if (!wechatPayService.verifyNotifySign(request, body)) {
            log.warn("[微信回调] 签名验证失败");
            response.getWriter().write(wechatPayService.failResponse());
            return;
        }

        try {
            // 解析解密后的回调数据
            var notifyData = wechatPayService.parseNotifyData(body);
            if (notifyData != null) {
                String orderNo = (String) notifyData.get("out_trade_no");
                String tradeNo = (String) notifyData.get("transaction_id");
                String tradeStatus = (String) notifyData.get("trade_state");
                if (orderNo != null && "SUCCESS".equals(tradeStatus)) {
                    orderService.processPayCallback(orderNo, tradeNo);
                    logService.logPay(orderNo, "微信支付回调成功，交易状态: " + tradeStatus);
                }
            }
            response.getWriter().write(wechatPayService.successResponse());
        } catch (Exception e) {
            log.error("[微信回调] 处理失败", e);
            // 幂等：已支付订单也返回成功，避免微信重复推送
            response.getWriter().write(wechatPayService.successResponse());
        }
    }

    /**
     * 支付宝支付回调
     */
    @PostMapping("/alipay")
    public void alipayNotify(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String ip = IpUtil.getClientIp(request);

        // IP白名单校验（从数据库动态加载，支持CIDR）
        String[] alipayIps = getAlipayNotifyIps();
        if (!IpUtil.isIpAllowed(ip, alipayIps)) {
            log.warn("[支付宝回调] IP不在白名单: {}，白名单: {}", ip, String.join(",", alipayIps));
            response.getWriter().write(alipayService.failResponse());
            return;
        }

        var params = alipayService.parseNotifyParams(request);

        // 官方RSA2签名验证
        if (!alipayService.verifyNotifySign(params)) {
            log.warn("[支付宝回调] 签名验证失败");
            response.getWriter().write(alipayService.failResponse());
            return;
        }

        try {
            String orderNo = params.get("out_trade_no");
            String tradeNo = params.get("trade_no");
            String tradeStatus = params.get("trade_status");
            // 只处理交易成功状态
            if (orderNo != null && "TRADE_SUCCESS".equals(tradeStatus)) {
                orderService.processPayCallback(orderNo, tradeNo);
                logService.logPay(orderNo, "支付宝支付回调成功: " + params.toString());
            }
            response.getWriter().write(alipayService.successResponse());
        } catch (Exception e) {
            log.error("[支付宝回调] 处理失败", e);
            // 幂等返回
            response.getWriter().write(alipayService.successResponse());
        }
    }

    /**
     * 从数据库获取微信回调IP白名单
     * 配置格式：逗号分隔的IP或CIDR，如：101.226.0.0/16,140.210.0.0/16,127.0.0.1
     */
    private String[] getWechatNotifyIps() {
        return systemConfigRepository.findByConfigKey("wechat_notify_ips")
                .map(cfg -> IpUtil.parseWhitelist(cfg.getConfigValue()))
                .orElse(IpUtil.parseWhitelist(DEV_WECHAT_IPS));
    }

    /**
     * 从数据库获取支付宝回调IP白名单
     */
    private String[] getAlipayNotifyIps() {
        return systemConfigRepository.findByConfigKey("alipay_notify_ips")
                .map(cfg -> IpUtil.parseWhitelist(cfg.getConfigValue()))
                .orElse(IpUtil.parseWhitelist(DEV_ALIPAY_IPS));
    }
}
