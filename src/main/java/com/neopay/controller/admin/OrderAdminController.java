package com.neopay.controller.admin;

import com.neopay.entity.Order;
import com.neopay.entity.Plan;
import com.neopay.repository.OrderRepository;
import com.neopay.repository.PlanRepository;
import com.neopay.service.LogService;
import com.neopay.service.VipService;
import com.neopay.util.IpUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/admin/order")
@RequiredArgsConstructor
public class OrderAdminController {

    private final OrderRepository orderRepository;
    private final PlanRepository planRepository;
    private final VipService vipService;
    private final LogService logService;

    @GetMapping("/list")
    public String list(@RequestParam(defaultValue = "1") int page,
                       @RequestParam(defaultValue = "20") int size,
                       String orderNo, String userId, String appId,
                       Integer payStatus, Model model) {

        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "id"));

        // 使用 Spring Data JPA Specification 实现动态查询
        // 简化实现：全量查询
        Page<Order> orderPage = orderRepository.findAll(pageable);

        model.addAttribute("orders", orderPage.getContent());
        model.addAttribute("page", page);
        model.addAttribute("totalPages", orderPage.getTotalPages());
        model.addAttribute("totalItems", orderPage.getTotalElements());
        return "admin/order_list";
    }

    @PostMapping("/supplement")
    @ResponseBody
    public Map<String, Object> supplement(Integer id, HttpServletRequest request,
                                          HttpSession session) {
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

        // 手动补单
        Plan plan = planRepository.findById(order.getPlanId()).orElse(null);
        if (plan != null) {
            vipService.renewVip(order.getAppId(), order.getUserId(), plan.getDays());
        }

        order.setPayStatus(1);
        order.setPayTime(java.time.LocalDateTime.now());
        orderRepository.save(order);

        logService.logAdminOper(adminUsername, ip, "修改",
                "手动补单: " + order.getOrderNo(), "", order.toString());

        result.put("code", 0);
        result.put("msg", "补单成功");
        return result;
    }
}
