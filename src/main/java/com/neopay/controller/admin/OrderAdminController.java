package com.neopay.controller.admin;

import com.neopay.entity.Order;
import com.neopay.entity.Plan;
import com.neopay.repository.OrderRepository;
import com.neopay.repository.PlanRepository;
import com.neopay.service.LogService;
import com.neopay.service.VipService;
import com.neopay.util.IpUtil;
import jakarta.persistence.criteria.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

/**
 * 订单管理后台
 */
@Controller
@RequestMapping("/admin/order")
@RequiredArgsConstructor
public class OrderAdminController {

    private final OrderRepository orderRepository;
    private final PlanRepository planRepository;
    private final VipService vipService;
    private final LogService logService;

    /**
     * 订单列表（支持多条件搜索）
     */
    @GetMapping("/list")
    public String list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            String orderNo,
            String userId,
            String appId,
            Integer payStatus,
            String payType,
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            Model model) {

        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "id"));

        // 构建动态查询条件（JpaSpecificationExecutor）
        Specification<Order> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (orderNo != null && !orderNo.isBlank()) {
                predicates.add(cb.like(root.get("orderNo"), "%" + orderNo.trim() + "%"));
            }
            if (userId != null && !userId.isBlank()) {
                predicates.add(cb.like(root.get("userId"), "%" + userId.trim() + "%"));
            }
            if (appId != null && !appId.isBlank()) {
                predicates.add(cb.like(root.get("appId"), "%" + appId.trim() + "%"));
            }
            if (payStatus != null) {
                predicates.add(cb.equal(root.get("payStatus"), payStatus));
            }
            if (payType != null && !payType.isBlank()) {
                predicates.add(cb.equal(root.get("payType"), payType));
            }
            if (startDate != null) {
                LocalDateTime start = startDate.atStartOfDay();
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), start));
            }
            if (endDate != null) {
                LocalDateTime end = endDate.atTime(LocalTime.MAX);
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), end));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<Order> orderPage = orderRepository.findAll(spec, pageable);

        model.addAttribute("orders", orderPage.getContent());
        model.addAttribute("page", page);
        model.addAttribute("totalPages", orderPage.getTotalPages());
        model.addAttribute("totalItems", orderPage.getTotalElements());
        // 回填搜索条件
        model.addAttribute("orderNo", orderNo);
        model.addAttribute("userId", userId);
        model.addAttribute("appId", appId);
        model.addAttribute("payStatus", payStatus);
        model.addAttribute("payType", payType);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);

        return "admin/order_list";
    }

    /**
     * 手动补单
     */
    @PostMapping("/supplement")
    @ResponseBody
    public Map<String, Object> supplement(Integer id, HttpServletRequest request, HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        String adminUsername = (String) session.getAttribute("admin_username");
        String ip = IpUtil.getClientIp(request);

        var opt = orderRepository.findById(id);
        if (opt.isEmpty()) {
            result.put("code", -1);
            result.put("msg", "订单不存在");
            return result;
        }

        Order order = opt.get();
        if (order.getPayStatus() == 1) {
            result.put("code", -1);
            result.put("msg", "订单已支付，无需补单");
            return result;
        }

        // 手动补单：续费VIP
        Plan plan = planRepository.findById(order.getPlanId()).orElse(null);
        if (plan != null) {
            vipService.renewVip(order.getAppId(), order.getUserId(), plan.getDays());
        }

        order.setPayStatus(1);
        order.setPayTime(LocalDateTime.now());
        orderRepository.save(order);

        logService.logAdminOper(adminUsername, ip, "修改",
                "手动补单: " + order.getOrderNo(), "", order.toString());

        result.put("code", 0);
        result.put("msg", "补单成功");
        return result;
    }
}
