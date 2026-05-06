package com.neopay.service;

import com.neopay.repository.AdminRepository;
import com.neopay.repository.OrderRepository;
import com.neopay.repository.PlanRepository;
import com.neopay.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class StatService {

    private final ProductRepository productRepository;
    private final PlanRepository planRepository;
    private final OrderRepository orderRepository;
    private final AdminRepository adminRepository;

    /**
     * 获取后台统计数据
     */
    public Map<String, Object> getDashboardStats() {
        Map<String, Object> stats = new HashMap<>();

        long productCount = productRepository.count();
        long planCount = planRepository.count();
        long orderCount = orderRepository.count();
        long adminCount = adminRepository.count();

        // 今日订单数
        LocalDateTime todayStart = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        // 这里简化处理，实际可能需要Specification查询

        stats.put("productCount", productCount);
        stats.put("planCount", planCount);
        stats.put("orderCount", orderCount);
        stats.put("adminCount", adminCount);

        return stats;
    }
}
