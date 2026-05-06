package com.neopay.controller.api;

import com.neopay.entity.Product;
import com.neopay.service.VipService;
import com.neopay.util.ApiSignValidator;
import com.neopay.util.ResponseUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * POST /api/user/check  - 校验用户会员状态
 * POST /api/user/info   - 获取用户会员详情
 */
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final ApiSignValidator apiSignValidator;
    private final VipService vipService;

    @PostMapping("/check")
    public Map<String, Object> checkVip(HttpServletRequest request) {
        Map<String, String> params = getParamsFromRequest(request);

        // 验证签名
        Map<String, Object> validateResult = apiSignValidator.validate(params);
        if ((int) validateResult.get("code") != ResponseUtil.SUCCESS) {
            return validateResult;
        }

        Product product = (Product) validateResult.get("product");
        String userId = params.get("user_id");

        if (userId == null || userId.isEmpty()) {
            return ResponseUtil.fail(ResponseUtil.PARAM_INVALID, "用户ID不能为空");
        }

        boolean isVip = vipService.isVip(product.getAppId(), userId);
        Map<String, Object> data = new HashMap<>();
        data.put("is_vip", isVip);
        data.put("expire_time", "");

        vipService.findVip(product.getAppId(), userId).ifPresent(vip -> {
            data.put("expire_time", vip.getExpireTime()
                    .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        });

        return ResponseUtil.success(data);
    }

    @PostMapping("/info")
    public Map<String, Object> userInfo(HttpServletRequest request) {
        Map<String, String> params = getParamsFromRequest(request);

        // 验证签名
        Map<String, Object> validateResult = apiSignValidator.validate(params);
        if ((int) validateResult.get("code") != ResponseUtil.SUCCESS) {
            return validateResult;
        }

        Product product = (Product) validateResult.get("product");
        String userId = params.get("user_id");

        if (userId == null || userId.isEmpty()) {
            return ResponseUtil.fail(ResponseUtil.PARAM_INVALID, "用户ID不能为空");
        }

        boolean isVip = vipService.isVip(product.getAppId(), userId);
        long remainingDays = vipService.getRemainingDays(product.getAppId(), userId);

        Map<String, Object> data = new HashMap<>();
        data.put("is_vip", isVip);
        data.put("remaining_days", remainingDays);
        data.put("expire_time", "");
        data.put("create_time", "");

        vipService.findVip(product.getAppId(), userId).ifPresent(vip -> {
            data.put("expire_time", vip.getExpireTime()
                    .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            if (vip.getCreatedAt() != null) {
                data.put("create_time", vip.getCreatedAt()
                        .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            }
        });

        return ResponseUtil.success(data);
    }

    private Map<String, String> getParamsFromRequest(HttpServletRequest request) {
        Map<String, String> params = new HashMap<>();
        request.getParameterMap().forEach((key, value) -> {
            if (value.length > 0) {
                params.put(key, value[0]);
            }
        });
        return params;
    }
}
