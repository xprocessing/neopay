package com.neopay.service;

import com.neopay.entity.Order;
import com.neopay.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import jakarta.persistence.criteria.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 数据统计服务
 */
@Service
@RequiredArgsConstructor
public class StatService {

    private final ProductRepository productRepository;
    private final PlanRepository planRepository;
    private final OrderRepository orderRepository;
    private final AdminRepository adminRepository;

    /**
     * 获取后台Dashboard统计数据
     */
    public Map<String, Object> getDashboardStats() {
        Map<String, Object> stats = new HashMap<>();

        LocalDateTime todayStart = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        LocalDateTime todayEnd = LocalDateTime.of(LocalDate.now(), LocalTime.MAX);

        // 基础计数
        stats.put("productCount", productRepository.count());
        stats.put("planCount", planRepository.count());
        stats.put("orderCount", orderRepository.count());
        stats.put("adminCount", adminRepository.count());

        // 今日订单数（SQL count）
        long todayOrderCount = orderRepository.countByCreatedAtBetween(todayStart, todayEnd);
        stats.put("todayOrderCount", todayOrderCount);

        // 今日已支付订单数
        long todayPaidCount = orderRepository.countByPayStatusAndCreatedAtBetween(1, todayStart, todayEnd);
        stats.put("todayPaidCount", todayPaidCount);

        // 今日收入（SQL SUM）
        BigDecimal todayRevenue = orderRepository.sumPaidAmountBetween(todayStart, todayEnd);
        stats.put("todayRevenue", todayRevenue != null ? todayRevenue : BigDecimal.ZERO);

        // 总收入（所有已支付订单）
        BigDecimal totalRevenue = orderRepository.findAll(
                        (Specification<Order>) (root, query, cb) ->
                                cb.equal(root.get("payStatus"), 1))
                .stream()
                .map(Order::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        stats.put("totalRevenue", totalRevenue);

        stats.put("todayDate", LocalDate.now().toString());

        return stats;
    }
}
