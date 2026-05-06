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
 * 支付宝支付封装（简化实现，需配合支付宝SDK）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AlipayService {

    private final PayConfigRepository payConfigRepository;

    /**
     * 获取解密后的支付宝支付配置
     */
    private JSONObject getConfig() {
        Optional<PayConfig> configOpt = payConfigRepository.findByPayCode("alipay");
        if (configOpt.isEmpty() || configOpt.get().getStatus() != 1) {
            throw new RuntimeException("支付宝支付未配置或已禁用");
        }
        String decrypted = AesUtil.decrypt(configOpt.get().getConfig());
        return JSON.parseObject(decrypted);
    }

    /**
     * 生成支付宝支付页面URL
     */
    public String createPayUrl(String orderNo, String amount, String subject) {
        JSONObject config = getConfig();
        // 实际项目中调用 alipay-sdk 生成支付链接
        // 此处演示返回结构
        return "https://pay.gongziyu.com/pay/alipay/" + orderNo;
    }

    /**
     * 验证支付宝回调签名
     */
    public boolean verifyNotifySign(Map<String, String> params) {
        JSONObject config = getConfig();
        // 正式环境需要：
        // 1. 验证支付宝签名
        // 2. 验证回调IP白名单
        // 3. 验证notify_id
        return true;
    }

    /**
     * 解析支付宝回调参数
     */
    public Map<String, String> parseNotifyParams(HttpServletRequest request) {
        Map<String, String> params = new HashMap<>();
        Map<String, String[]> requestParams = request.getParameterMap();
        for (Map.Entry<String, String[]> entry : requestParams.entrySet()) {
            String[] values = entry.getValue();
            if (values != null && values.length > 0) {
                params.put(entry.getKey(), values[0]);
            }
        }
        return params;
    }

    /**
     * 支付宝回调成功响应
     */
    public String successResponse() {
        return "success";
    }

    /**
     * 支付宝回调失败响应
     */
    public String failResponse() {
        return "fail";
    }
}
