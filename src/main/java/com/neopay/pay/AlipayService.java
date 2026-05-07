package com.neopay.pay;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.alipay.api.*;
import com.alipay.api.internal.util.AlipaySignature;
import com.alipay.api.request.*;
import com.alipay.api.response.*;
import com.neopay.entity.PayConfig;
import com.neopay.repository.PayConfigRepository;
import com.neopay.util.AesUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.HttpServletRequest;
import java.util.*;

/**
 * 支付宝支付集成（alipay-sdk-java 4.x）
 * 官方文档：https://opendocs.alipay.com/apis/
 */
@Slf4j
@Service
public class AlipayService {

    private final PayConfigRepository payConfigRepository;
    private volatile AlipayClient alipayClient;

    public AlipayService(PayConfigRepository payConfigRepository) {
        this.payConfigRepository = payConfigRepository;
    }

    /**
     * 初始化支付宝客户端（懒加载+缓存）
     */
    @PostConstruct
    public void init() {
        try {
            JSONObject cfg = getConfig();
            this.alipayClient = new DefaultAlipayClient(
                    "https://openapi.alipay.com/gateway.do",  // 生产网关
                    cfg.getString("app_id"),
                    cfg.getString("merchant_private_key"),
                    "json",
                    "UTF-8",
                    cfg.getString("alipay_public_key"),
                    "RSA2"
            );
            log.info("[支付宝] 初始化成功，AppId: {}", cfg.getString("app_id"));
        } catch (Exception e) {
            log.error("[支付宝] 初始化失败", e);
        }
    }

    /**
     * 获取配置（解密后）
     */
    private JSONObject getConfig() {
        Optional<PayConfig> configOpt = payConfigRepository.findByPayCode("alipay");
        if (configOpt.isEmpty() || configOpt.get().getStatus() != 1) {
            throw new RuntimeException("支付宝未配置或已禁用");
        }
        String decrypted = AesUtil.decrypt(configOpt.get().getConfig());
        return JSON.parseObject(decrypted);
    }

    /**
     * 获取支付宝客户端（懒加载）
     */
    private AlipayClient getClient() {
        if (this.alipayClient == null) {
            synchronized (this) {
                if (this.alipayClient == null) {
                    init();
                }
            }
        }
        return this.alipayClient;
    }

    /**
     * 当面付（扫码支付）—— 生成二维码链接
     * 对应微信 Native 支付
     *
     * @param orderNo   商户订单号（唯一）
     * @param amount    金额（元）
     * @param subject   商品标题
     * @param returnUrl 支付完成后跳转页面
     * @return 二维码链接（商家自行生成二维码图片）
     */
    public String createPayUrl(String orderNo, String amount, String subject, String returnUrl) {
        try {
            JSONObject cfg = getConfig();

            AlipayTradePrecreateRequest request = new AlipayTradePrecreateRequest();
            JSONObject bizContent = new JSONObject();
            bizContent.put("out_trade_no", orderNo);
            bizContent.put("total_amount", amount);
            bizContent.put("subject", subject);
            String notifyUrl = cfg.getString("notify_url");
            bizContent.put("notify_url", notifyUrl != null ? notifyUrl : "https://pay.gongziyu.com/api/pay/notify/alipay");
            if (returnUrl != null && !returnUrl.isBlank()) {
                bizContent.put("qr_code_timeout_express", "5m"); // 二维码有效期5分钟
            }
            request.setBizContent(bizContent.toJSONString());

            AlipayTradePrecreateResponse response = getClient().execute(request);

            if (response.isSuccess()) {
                log.info("[支付宝Precreate] 成功: out_trade_no={}, qr_code={}",
                        orderNo, response.getQrCode());
                return response.getQrCode();
            } else {
                log.error("[支付宝Precreate] 失败: out_trade_no={}, code={}, msg={}",
                        orderNo, response.getCode(), response.getMsg());
                return "ERROR:" + response.getSubMsg();
            }
        } catch (AlipayApiException e) {
            log.error("[支付宝Precreate] 异常: out_trade_no={}", orderNo, e);
            return "ERROR:" + e.getErrMsg();
        }
    }

    /**
     * 验证支付宝回调签名（RSA2）
     * 使用AlipaySignature.rsaCheckV1验签
     */
    public boolean verifyNotifySign(Map<String, String> params) {
        try {
            if (params == null || params.isEmpty()) {
                log.warn("[支付宝验签] 参数为空");
                return false;
            }
            JSONObject cfg = getConfig();
            String alipayPublicKey = cfg.getString("alipay_public_key");
            String signType = params.get("sign_type");
            String charset = "UTF-8";
            // RSA2验签
            boolean verified = AlipaySignature.rsaCheckV1(params, alipayPublicKey, charset, signType);
            if (!verified) {
                log.warn("[支付宝验签] 签名验证失败");
            }
            return verified;
        } catch (Exception e) {
            log.error("[支付宝验签] 验签异常", e);
            return false;
        }
    }

    /**
     * 解析支付宝回调参数（POST表单）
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
     * 查询订单状态
     */
    public String queryOrder(String orderNo) {
        try {
            AlipayTradeQueryRequest request = new AlipayTradeQueryRequest();
            request.setBizContent(JSONObject.of("out_trade_no", orderNo).toJSONString());
            AlipayTradeQueryResponse response = getClient().execute(request);
            return response.isSuccess() ? response.getTradeStatus() : "ERROR:" + response.getMsg();
        } catch (AlipayApiException e) {
            log.error("[支付宝Query] 异常: out_trade_no={}", orderNo, e);
            return "ERROR:" + e.getErrMsg();
        }
    }

    public String successResponse() {
        return "success";
    }

    public String failResponse() {
        return "fail";
    }
}
