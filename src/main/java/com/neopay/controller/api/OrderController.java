package com.neopay.controller.api;

import com.neopay.entity.Order;
import com.neopay.entity.Plan;
import com.neopay.entity.Product;
import com.neopay.repository.PlanRepository;
import com.neopay.service.OrderService;
import com.neopay.util.ApiSignValidator;
import com.neopay.util.ResponseUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * POST /api/order/create - 创建支付订单
 * POST /api/order/query  - 查询订单状态
 */
@RestController
@RequestMapping("/api/order")
@RequiredArgsConstructor
public class OrderController {

    private final ApiSignValidator apiSignValidator;
    private final OrderService orderService;
    private final PlanRepository planRepository;

    @PostMapping("/create")
    public Map<String, Object> createOrder(HttpServletRequest request) {
        Map<String, String> params = getParamsFromRequest(request);

        // 验证签名
        Map<String, Object> validateResult = apiSignValidator.validate(params);
        if ((int) validateResult.get("code") != ResponseUtil.SUCCESS) {
            return validateResult;
        }

        Product product = (Product) validateResult.get("product");

        String userId = params.get("user_id");
        String planIdStr = params.get("plan_id");
        String payType = params.get("pay_type");
        String returnUrl = params.get("return_url");

        // 参数校验
        if (userId == null || userId.isEmpty()) {
            return ResponseUtil.fail(ResponseUtil.PARAM_INVALID, "用户ID不能为空");
        }
        if (planIdStr == null || planIdStr.isEmpty()) {
            return ResponseUtil.fail(ResponseUtil.PARAM_INVALID, "套餐ID不能为空");
        }
        if (payType == null || (!"alipay".equals(payType) && !"wechat".equals(payType))) {
            return ResponseUtil.fail(ResponseUtil.PARAM_INVALID, "支付类型必须为 alipay 或 wechat");
        }

        int planId;
        try {
            planId = Integer.parseInt(planIdStr);
        } catch (NumberFormatException e) {
            return ResponseUtil.fail(ResponseUtil.PARAM_INVALID, "套餐ID格式错误");
        }

        try {
            Order order = orderService.createOrder(product, userId, planId, payType, returnUrl);
            Plan plan = planRepository.findById(planId).orElse(null);

            Map<String, Object> data = new HashMap<>();
            data.put("order_no", order.getOrderNo());
            data.put("pay_url", "/pay/" + order.getOrderNo());
            data.put("amount", order.getAmount());
            data.put("plan_name", plan != null ? plan.getName() : "");

            return ResponseUtil.success(data);
        } catch (IllegalArgumentException e) {
            return ResponseUtil.fail(ResponseUtil.PARAM_INVALID, e.getMessage());
        }
    }

    @PostMapping("/query")
    public Map<String, Object> queryOrder(HttpServletRequest request) {
        Map<String, String> params = getParamsFromRequest(request);

        // 验证签名
        Map<String, Object> validateResult = apiSignValidator.validate(params);
        if ((int) validateResult.get("code") != ResponseUtil.SUCCESS) {
            return validateResult;
        }

        String orderNo = params.get("order_no");
        if (orderNo == null || orderNo.isEmpty()) {
            return ResponseUtil.fail(ResponseUtil.PARAM_INVALID, "订单号不能为空");
        }

        return orderService.findByOrderNo(orderNo)
                .map(order -> {
                    Map<String, Object> data = new HashMap<>();
                    data.put("order_no", order.getOrderNo());
                    data.put("pay_status", order.getPayStatus());
                    data.put("amount", order.getAmount());
                    data.put("pay_type", order.getPayType());
                    data.put("trade_no", order.getTradeNo() != null ? order.getTradeNo() : "");
                    data.put("pay_time", order.getPayTime() != null
                            ? order.getPayTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
                            : "");
                    return ResponseUtil.success(data);
                })
                .orElse(ResponseUtil.fail(ResponseUtil.ORDER_NOT_FOUND, "订单不存在"));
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
