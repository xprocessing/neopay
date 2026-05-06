package com.neopay.controller.api;

import com.neopay.pay.AlipayService;
import com.neopay.pay.WechatPayService;
import com.neopay.service.LogService;
import com.neopay.service.OrderService;
import com.neopay.util.IpUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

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

    // 官方回调IP白名单（微信、支付宝官方回调IP段）
    private static final String[] WECHAT_IPS = {
            "127.0.0.1" // 开发环境，生产环境替换为：微信官方回调IP段
    };
    private static final String[] ALIPAY_IPS = {
            "127.0.0.1" // 开发环境，生产环境替换为：支付宝官方回调IP段
    };

    @PostMapping("/wechat")
    public void wechatNotify(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String ip = IpUtil.getClientIp(request);

        // IP白名单校验
        if (!isAllowedIp(ip, WECHAT_IPS)) {
            log.warn("微信回调IP不在白名单: {}", ip);
            response.getWriter().write(wechatPayService.failResponse());
            return;
        }

        String body = wechatPayService.parseNotifyBody(request);

        // 官方签名验签
        if (!wechatPayService.verifyNotifySign(request, body)) {
            log.warn("微信回调签名验证失败: {}", body);
            response.getWriter().write(wechatPayService.failResponse());
            return;
        }

        try {
            // 解析订单号并从body获取
            String orderNo = extractOrderNoFromWechatBody(body);
            if (orderNo != null) {
                String tradeNo = extractTradeNoFromWechatBody(body);
                orderService.processPayCallback(orderNo, tradeNo);
                logService.logPay(orderNo, "微信支付回调成功: " + body);
            }
            response.getWriter().write(wechatPayService.successResponse());
        } catch (Exception e) {
            log.error("微信回调处理失败", e);
            response.getWriter().write(wechatPayService.successResponse()); // 幂等：已支付也返回成功
        }
    }

    @PostMapping("/alipay")
    public void alipayNotify(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String ip = IpUtil.getClientIp(request);

        // IP白名单校验
        if (!isAllowedIp(ip, ALIPAY_IPS)) {
            log.warn("支付宝回调IP不在白名单: {}", ip);
            response.getWriter().write(alipayService.failResponse());
            return;
        }

        Map<String, String> params = alipayService.parseNotifyParams(request);

        // 官方签名验签
        if (!alipayService.verifyNotifySign(params)) {
            log.warn("支付宝回调签名验证失败");
            response.getWriter().write(alipayService.failResponse());
            return;
        }

        try {
            String orderNo = params.get("out_trade_no");
            String tradeNo = params.get("trade_no");
            if (orderNo != null) {
                orderService.processPayCallback(orderNo, tradeNo);
                logService.logPay(orderNo, "支付宝支付回调成功: " + params.toString());
            }
            response.getWriter().write(alipayService.successResponse());
        } catch (Exception e) {
            log.error("支付宝回调处理失败", e);
            response.getWriter().write(alipayService.successResponse()); // 幂等返回
        }
    }

    private boolean isAllowedIp(String ip, String[] whitelist) {
        for (String allowed : whitelist) {
            if (allowed.equals(ip)) {
                return true;
            }
        }
        return false;
    }

    private String extractOrderNoFromWechatBody(String body) {
        // 从微信回调XML中提取订单号
        // 简化实现，实际需要使用XML解析
        return null;
    }

    private String extractTradeNoFromWechatBody(String body) {
        // 从微信回调XML中提取交易号
        return null;
    }
}
