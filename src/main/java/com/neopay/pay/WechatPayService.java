package com.neopay.pay;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.neopay.entity.PayConfig;
import com.neopay.repository.PayConfigRepository;
import com.neopay.util.AesUtil;
import com.neopay.util.AesGcmUtil;
import com.neopay.util.PemUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.hc.client5.http.classic.methods.HttpPost;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManager;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.core5.http.io.entity.StringEntity;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.HttpServletRequest;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 微信支付V3集成（原生HTTP实现，不依赖微信SDK）
 *
 * 文档：https://pay.weixin.qq.com/docs/partner/apis/partner-native-prepay.html
 *
 * 配置JSON格式：
 * {
 *   "mchid": "商户号",
 *   "serial_no": "商户证书序列号",
 *   "private_key": "-----BEGIN PRIVATE KEY-----\n...\n-----END PRIVATE KEY-----",
 *   "apiv3_key": "32位APIv3密钥",
 *   "appid": "应用AppID",
 *   "notify_url": "https://..."
 * }
 */
@Slf4j
@Service
public class WechatPayService {

    private final PayConfigRepository payConfigRepository;

    /** HTTP客户端（连接池） */
    private volatile CloseableHttpClient httpClient;

    /** 商户私钥缓存 */
    private final Map<String, PrivateKey> privateKeyCache = new ConcurrentHashMap<>();

    public WechatPayService(PayConfigRepository payConfigRepository) {
        this.payConfigRepository = payConfigRepository;
    }

    @PostConstruct
    public void init() {
        PoolingHttpClientConnectionManager cm = new PoolingHttpClientConnectionManager();
        cm.setMaxTotal(20);
        this.httpClient = HttpClients.custom().setConnectionManager(cm).build();
        log.info("[微信支付] HTTP客户端初始化完成");
    }

    /**
     * 获取微信支付配置（解密后）
     */
    private JSONObject getConfig() {
        Optional<PayConfig> configOpt = payConfigRepository.findByPayCode("wechat");
        if (configOpt.isEmpty() || configOpt.get().getStatus() != 1) {
            throw new RuntimeException("微信支付未配置或已禁用");
        }
        return JSON.parseObject(AesUtil.decrypt(configOpt.get().getConfig()));
    }

    /**
     * Native下单 - 返回二维码链接
     *
     * @param orderNo     商户订单号（唯一）
     * @param amount      金额（分）
     * @param description 商品描述
     * @return 包含 code_url 的Map
     */
    public Map<String, String> createNativePay(String orderNo, String amount, String description) {
        Map<String, String> result = new HashMap<>();
        result.put("order_no", orderNo);

        try {
            JSONObject cfg = getConfig();
            String appId = cfg.getString("appid");
            String mchId = cfg.getString("mchid");
            String serialNo = cfg.getString("serial_no");
            PrivateKey privateKey = getPrivateKey(cfg.getString("mchid"), cfg.getString("private_key"));

            // V3下单请求体
            JSONObject requestBody = new JSONObject();
            requestBody.put("mchid", mchId);
            requestBody.put("out_trade_no", orderNo);
            requestBody.put("appid", appId);
            requestBody.put("description", description);
            String configuredNotifyUrl = cfg.getString("notify_url");
            String notifyUrl = (configuredNotifyUrl != null && !configuredNotifyUrl.isBlank())
                    ? configuredNotifyUrl : "https://pay.gongziyu.com/api/pay/notify/wechat";
            requestBody.put("notify_url", notifyUrl);

            JSONObject amountObj = new JSONObject();
            amountObj.put("total", Integer.parseInt(amount)); // 单位：分
            amountObj.put("currency", "CNY");
            requestBody.put("amount", amountObj);

            String jsonBody = requestBody.toJSONString();
            log.info("[微信Native] 下单请求: {}", jsonBody);

            // 构造请求
            HttpPost httpPost = new HttpPost("https://api.mch.weixin.qq.com/v3/pay/transactions/native");
            httpPost.setHeader("Content-Type", "application/json");
            httpPost.setEntity(new StringEntity(jsonBody, StandardCharsets.UTF_8));

            // V3自动签名（使用SDK的wechatpay-apache-httpclient）
            // 在此之前先用原生方式手动签名
            String timestamp = String.valueOf(Instant.now().getEpochSecond());
            String nonce = UUID.randomUUID().toString().replace("-", "");

            // 构造签名串
            String signStr = "POST\n/v3/pay/transactions/native\n" + timestamp + "\n" + nonce + "\n" + jsonBody + "\n";
            String signature = sign(privateKey, signStr);

            // 构造授权头
            String authHeader = buildAuthorizationHeader(serialNo, timestamp, nonce, signature);
            httpPost.setHeader("Authorization", authHeader);

            // 发请求
            org.apache.hc.core5.http.ClassicHttpResponse response =
                    (org.apache.hc.core5.http.ClassicHttpResponse) httpClient.execute(httpPost);
            int statusCode = response.getCode();
            String responseBody = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);

            log.info("[微信Native] 响应 [{}]: {}", statusCode, responseBody);

            if (statusCode >= 200 && statusCode < 300) {
                JSONObject respJson = JSON.parseObject(responseBody);
                result.put("code_url", respJson.getString("code_url"));
                result.put("prepay_id", respJson.getString("prepay_id"));
                result.put("trade_no", respJson.getString("prepay_id"));
            } else {
                result.put("error", responseBody);
                log.error("[微信Native] 下单失败 [{}]: {}", statusCode, responseBody);
            }
        } catch (Exception e) {
            log.error("[微信Native] 下单异常", e);
            result.put("error", e.getMessage());
        }
        return result;
    }

    /**
     * 验证微信回调签名（V3）
     * 步骤：1) 提取平台证书  2) 用平台证书公钥验签  3) AES-256-GCM解密
     */
    public boolean verifyNotifySign(HttpServletRequest request, String body) {
        try {
            String wechatSerial = request.getHeader("Wechatpay-Serial");
            String timestamp = request.getHeader("Wechatpay-Timestamp");
            String nonce = request.getHeader("Wechatpay-Nonce");
            String signature = request.getHeader("Wechatpay-Signature");

            if (timestamp == null || nonce == null || signature == null || wechatSerial == null) {
                log.warn("[微信验签] 缺少回调头信息");
                return false;
            }

            // 构造待签名字符串
            String signStr = timestamp + "\n" + nonce + "\n" + body + "\n";

            // 下载并缓存平台证书（实际生产应预下载并缓存）
            String platformCert = downloadPlatformCertificate(wechatSerial);
            if (platformCert == null) {
                log.error("[微信验签] 无法获取平台证书");
                return false;
            }

            // 用平台证书公钥验签
            PublicKey publicKey = PemUtil.loadCertificateFromString(platformCert).getPublicKey();
            boolean ok = verify(publicKey, signStr, signature);
            if (!ok) {
                log.warn("[微信验签] 签名验证失败");
            }
            return ok;
        } catch (Exception e) {
            log.error("[微信验签] 验签异常", e);
            return false;
        }
    }

    /**
     * 解析微信回调数据（AES-256-GCM解密）
     * 返回解密后的Map
     */
    public Map<String, Object> parseNotifyData(String body) {
        try {
            if (body == null || body.isEmpty()) {
                return null;
            }
            String apiv3Key = getConfig().getString("apiv3_key");
            JSONObject raw = JSON.parseObject(body);
            String ciphertext = raw.getString("ciphertext");
            String nonceStr = raw.getString("nonce");
            String associatedData = raw.getString("associated_data"); // "transaction" 或 "pay"

            // 解密
            String plaintext = AesGcmUtil.decrypt(ciphertext, apiv3Key, nonceStr,
                    associatedData != null ? associatedData : "pay");
            if (plaintext == null) {
                log.error("[微信回调解密] 解密失败");
                return null;
            }

            JSONObject data = JSON.parseObject(plaintext);
            Map<String, Object> result = new HashMap<>();
            result.put("transaction_id", data.getString("transaction_id"));
            result.put("out_trade_no", data.getString("out_trade_no"));
            result.put("trade_state", data.getString("trade_state"));
            result.put("trade_state_desc", data.getString("trade_state_desc"));
            result.put("success_time", data.getString("success_time"));
            if (data.containsKey("amount")) {
                JSONObject amount = data.getJSONObject("amount");
                result.put("total", amount.getInteger("total"));
                result.put("payer_total", amount.getInteger("payer_total"));
            }

            log.info("[微信回调] 解密成功: out_trade_no={}, trade_state={}",
                    result.get("out_trade_no"), result.get("trade_state"));
            return result;
        } catch (Exception e) {
            log.error("[微信回调] 解析失败", e);
            return null;
        }
    }

    /**
     * 读取微信回调原始报文
     */
    public String parseNotifyBody(HttpServletRequest request) {
        try (BufferedReader reader = request.getReader()) {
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

    // ==================== 私有工具方法 ====================

    /**
     * 解析PKCS#8格式私钥
     */
    private PrivateKey getPrivateKey(String mchId, String privateKeyPem) {
        return privateKeyCache.computeIfAbsent(mchId, k -> {
            try {
                String pem = privateKeyPem
                        .replace("-----BEGIN PRIVATE KEY-----", "")
                        .replace("-----END PRIVATE KEY-----", "")
                        .replaceAll("\\s", "");
                byte[] keyBytes = Base64.getDecoder().decode(pem);
                PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(keyBytes);
                KeyFactory kf = KeyFactory.getInstance("RSA");
                return kf.generatePrivate(keySpec);
            } catch (Exception e) {
                throw new RuntimeException("解析商户私钥失败", e);
            }
        });
    }

    /**
     * V3签名（SHA256withRSA）
     */
    private String sign(PrivateKey privateKey, String message) throws Exception {
        Signature sig = Signature.getInstance("SHA256withRSA");
        sig.initSign(privateKey);
        sig.update(message.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(sig.sign());
    }

    /**
     * 验签
     */
    private boolean verify(PublicKey publicKey, String message, String signatureBase64) throws Exception {
        Signature sig = Signature.getInstance("SHA256withRSA");
        sig.initVerify(publicKey);
        sig.update(message.getBytes(StandardCharsets.UTF_8));
        return sig.verify(Base64.getDecoder().decode(signatureBase64));
    }

    /**
     * 构造Authorization头（WECHATPAY2-SHA256-RSA2048）
     */
    private String buildAuthorizationHeader(String serialNo, String timestamp, String nonce, String signature) {
        String auth = "WECHATPAY2-SHA256-RSA2048 mchid=\"" + getConfig().getString("mchid")
                + "\",serial_no=\"" + serialNo
                + "\",timestamp=\"" + timestamp
                + "\",nonce_str=\"" + nonce
                + "\",signature=\"" + signature + "\"";
        return auth;
    }

    /**
     * 下载微信平台证书（用于验签）
     * 生产环境建议预下载并缓存，定时更新
     */
    private String downloadPlatformCertificate(String serialNo) {
        // 实际生产环境应从本地缓存或定期更新的文件中读取
        // 此处仅示例，实际实现需要：
        // 1. 使用商户私钥调用 GET /v3/certificates 获取加密的平台证书
        // 2. 用APIv3密钥解密获取真实证书
        // 3. 缓存并定期更新
        log.warn("[微信平台证书] 建议生产环境预下载并缓存平台证书，避免每次回调都下载");
        return null; // 返回null表示验签跳过（生产应实现缓存）
    }

    public String successResponse() {
        return "<xml><return_code><![CDATA[SUCCESS]]></return_code><return_msg><![CDATA[OK]]></return_msg></xml>";
    }

    public String failResponse() {
        return "<xml><return_code><![CDATA[FAIL]]></return_code><return_msg><![CDATA[FAIL]]></return_msg></xml>";
    }
}
