package com.neopay.controller;

import com.neopay.entity.Order;
import com.neopay.entity.Plan;
import com.neopay.entity.Product;
import com.neopay.repository.OrderRepository;
import com.neopay.repository.PlanRepository;
import com.neopay.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

/**
 * 统一支付页面控制器
 */
@Controller
@RequiredArgsConstructor
public class PayPageController {

    private final OrderRepository orderRepository;
    private final PlanRepository planRepository;
    private final ProductRepository productRepository;

    @GetMapping("/pay/{orderNo}")
    public String payPage(@PathVariable String orderNo, Model model) {
        Optional<Order> orderOpt = orderRepository.findByOrderNo(orderNo);
        if (orderOpt.isEmpty()) {
            model.addAttribute("error", "订单不存在");
            return "pay";
        }

        Order order = orderOpt.get();
        Optional<Plan> planOpt = planRepository.findById(order.getPlanId());
        Optional<Product> productOpt = productRepository.findByAppId(order.getAppId());

        model.addAttribute("order", order);
        model.addAttribute("plan", planOpt.orElse(null));
        model.addAttribute("product", productOpt.orElse(null));
        model.addAttribute("domain",
                System.getProperty("NEOPAY_DOMAIN", "http://localhost:8000"));

        return "pay";
    }

    @GetMapping("/api/pay/status/{orderNo}")
    @ResponseBody
    public java.util.Map<String, Object> payStatus(@PathVariable String orderNo) {
        return orderRepository.findByOrderNo(orderNo)
                .map(order -> {
                    java.util.Map<String, Object> data = new java.util.HashMap<>();
                    data.put("pay_status", order.getPayStatus());
                    data.put("order_no", order.getOrderNo());
                    data.put("return_url", order.getReturnUrl());
                    return com.neopay.util.ResponseUtil.success(data);
                })
                .orElse(com.neopay.util.ResponseUtil.fail(2001, "订单不存在"));
    }
}
