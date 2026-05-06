package com.neopay.service;

import com.neopay.entity.Order;
import com.neopay.entity.Plan;
import com.neopay.entity.Product;
import com.neopay.repository.OrderRepository;
import com.neopay.repository.PlanRepository;
import com.neopay.util.CommonUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final PlanRepository planRepository;
    private final VipService vipService;

    /**
     * 创建订单
     */
    @Transactional
    public Order createOrder(Product product, String userId, Integer planId,
                             String payType, String returnUrl) {
        // 查询套餐
        Plan plan = planRepository.findById(planId)
                .orElseThrow(() -> new IllegalArgumentException("套餐不存在"));

        // 校验套餐是否属于该产品
        if (!plan.getAppId().equals(product.getAppId())) {
            throw new IllegalArgumentException("套餐不属于该产品");
        }

        if (plan.getStatus() != 1) {
            throw new IllegalArgumentException("套餐已禁用");
        }

        // 生成订单号
        String orderNo;
        do {
            orderNo = CommonUtil.generateOrderNo();
        } while (orderRepository.existsByOrderNo(orderNo));

        // 创建订单
        Order order = new Order();
        order.setOrderNo(orderNo);
        order.setAppId(product.getAppId());
        order.setUserId(userId);
        order.setPlanId(planId);
        order.setAmount(plan.getPrice());
        order.setPayType(payType);
        order.setPayStatus(0);
        order.setReturnUrl(returnUrl != null ? returnUrl : "");

        return orderRepository.save(order);
    }

    /**
     * 查询订单
     */
    public Optional<Order> findByOrderNo(String orderNo) {
        return orderRepository.findByOrderNo(orderNo);
    }

    /**
     * 支付回调处理（幂等）
     */
    @Transactional
    public Order processPayCallback(String orderNo, String tradeNo) {
        Order order = orderRepository.findByOrderNo(orderNo)
                .orElseThrow(() -> new IllegalArgumentException("订单不存在"));

        // 幂等判断：已支付订单直接返回
        if (order.getPayStatus() == 1) {
            return order;
        }

        // 更新订单状态
        order.setPayStatus(1);
        order.setPayTime(LocalDateTime.now());
        if (tradeNo != null && !tradeNo.isEmpty()) {
            order.setTradeNo(tradeNo);
        }
        orderRepository.save(order);

        // 获取套餐信息，续费会员
        Plan plan = planRepository.findById(order.getPlanId())
                .orElseThrow(() -> new IllegalArgumentException("套餐不存在"));

        vipService.renewVip(order.getAppId(), order.getUserId(), plan.getDays());

        return order;
    }
}
