package com.neopay.controller.api;

import com.neopay.entity.Plan;
import com.neopay.entity.Product;
import com.neopay.repository.PlanRepository;
import com.neopay.util.ApiSignValidator;
import com.neopay.util.ResponseUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * GET /api/plan/list - 获取产品套餐列表
 */
@RestController
@RequestMapping("/api/plan")
@RequiredArgsConstructor
public class PlanController {

    private final ApiSignValidator apiSignValidator;
    private final PlanRepository planRepository;

    @GetMapping("/list")
    public Map<String, Object> list(HttpServletRequest request) {
        Map<String, String> params = getParamsFromRequest(request);

        // 验证签名
        Map<String, Object> validateResult = apiSignValidator.validate(params);
        if ((int) validateResult.get("code") != ResponseUtil.SUCCESS) {
            return validateResult;
        }

        Product product = (Product) validateResult.get("product");

        // 查询产品套餐列表
        List<Plan> plans = planRepository.findByAppIdAndStatusOrderBySortDesc(
                product.getAppId(), 1);

        return ResponseUtil.success(plans);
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
