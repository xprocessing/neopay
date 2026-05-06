package com.neopay.util;

import com.neopay.entity.Product;
import com.neopay.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class ApiSignValidator {

    private final ProductRepository productRepository;
    private final StringRedisTemplate redisTemplate;

    /**
     * 验证API请求签名
     * @return 验证成功返回包含 product 的成功Map，失败返回错误Map
     */
    public Map<String, Object> validate(Map<String, String> params) {
        String appId = params.get("app_id");
        String timestamp = params.get("timestamp");
        String nonce = params.get("nonce");
        String sign = params.get("sign");

        // 检查必填参数
        if (appId == null || timestamp == null || nonce == null || sign == null) {
            return ResponseUtil.fail(ResponseUtil.PARAM_INVALID,
                    "缺少必填参数：app_id、timestamp、nonce、sign");
        }

        // 验证时间戳
        if (!SignUtil.verifyTimestamp(timestamp)) {
            return ResponseUtil.fail(ResponseUtil.TIMESTAMP_EXPIRED,
                    "请求时间戳过期（超出±30秒误差）");
        }

        // 防重放校验
        if (!SignUtil.checkNonce(redisTemplate, nonce, timestamp)) {
            return ResponseUtil.fail(ResponseUtil.NONCE_REPLAY,
                    "nonce随机数重复，防重放拦截");
        }

        // 查询产品
        Optional<Product> productOpt = productRepository.findByAppId(appId);
        if (productOpt.isEmpty() || productOpt.get().getStatus() != 1) {
            return ResponseUtil.fail(ResponseUtil.PRODUCT_NOT_FOUND,
                    "产品不存在或已被禁用");
        }

        Product product = productOpt.get();

        // 验证签名
        if (!SignUtil.verifySign(params, product.getAppKey())) {
            return ResponseUtil.fail(ResponseUtil.SIGN_FAIL, "签名校验失败");
        }

        Map<String, Object> result = new HashMap<>();
        result.put("code", ResponseUtil.SUCCESS);
        result.put("product", product);
        return result;
    }
}
