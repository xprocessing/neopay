package com.neopay.pay;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.neopay.entity.PayConfig;
import com.neopay.repository.PayConfigRepository;
import com.neopay.util.AesUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import jakarta.servlet.http.HttpServletRequest;
import java.io.BufferedReader;
import java.util.*;

/**
 * 微信V3支付封装（简化实现，需配合微信官方JSSDK）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WechatPayService {

    private final PayConfigRepository payConfigRepository;

    /**
     * 获取解密后的微信支付配置
     */
    private JSONObject getConfig() {
        Optional<PayConfig> configOpt = payConfigRepository.findByPayCode("wechat");
        if (configOpt.isEmpty() || configOpt.get().getStatus() != 1) {
            throw new RuntimeException("微信支付未配置或已禁用");
        }
        String decrypted = AesUtil.decrypt(configOpt.get().getConfig());
        return JSON.parseObject(decrypted);
    }

    /**
     * 生成微信支付参数（Native支付）
     */
    public Map<String, String> createNativePay(String orderNo, String amount, String description) {
        JSONObject config = getConfig();
        // 实际项目中调用 wechatpayv3 SDK 生成支付参数
        // 此处演示返回结构
        Map<String, String> result = new HashMap<>();
        result.put("code_url", "weixin://pay/bizpayurl?pr=" + orderNo);
        result.put("order_no", orderNo);
        result.put("amount", amount);
        return result;
    }

    /**
     * 微信回调验证签名（简化版）
     */
    public boolean verifyNotifySign(HttpServletRequest request, String body) {
        JSONObject config = getConfig();
        // 正式环境需要：
        // 1. 验证微信签名 headers (Wechatpay-Signature, Wechatpay-Serial, Wechatpay-Timestamp, Wechatpay-Nonce)
        // 2. 验证平台证书
        // 3. 验证回调IP白名单
        return true;
    }

    /**
     * 解析微信回调通知
     */
    public String parseNotifyBody(HttpServletRequest request) {
        try {
            BufferedReader reader = request.getReader();
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            return sb.toString();
        } catch (Exception e) {
            log.error("读取微信回调内容失败", e);
            return "";
        }
    }

    /**
     * 获取微信回调成功响应
     */
    public String successResponse() {
        return "<xml><return_code><![CDATA[SUCCESS]]></return_code><return_msg><![CDATA[OK]]></return_msg></xml>";
    }

    /**
     * 获取微信回调失败响应
     */
    public String failResponse() {
        return "<xml><return_code><![CDATA[FAIL]]></return_code><return_msg><![CDATA[FAIL]]></return_msg></xml>";
    }
}
