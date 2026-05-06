package com.neopay.controller.admin;

import com.neopay.entity.Plan;
import com.neopay.repository.PlanRepository;
import com.neopay.repository.ProductRepository;
import com.neopay.service.LogService;
import com.neopay.util.IpUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/admin/plan")
@RequiredArgsConstructor
public class PlanAdminController {

    private final PlanRepository planRepository;
    private final ProductRepository productRepository;
    private final LogService logService;

    @GetMapping("/list")
    public String list(Model model) {
        model.addAttribute("plans", planRepository.findAll());
        return "admin/plan_list";
    }

    @GetMapping("/add")
    public String addPage(Model model) {
        model.addAttribute("products", productRepository.findAll());
        return "admin/plan_edit";
    }

    @GetMapping("/edit/{id}")
    public String editPage(@PathVariable Integer id, Model model) {
        planRepository.findById(id).ifPresent(p -> model.addAttribute("plan", p));
        model.addAttribute("products", productRepository.findAll());
        return "admin/plan_edit";
    }

    @PostMapping("/save")
    @ResponseBody
    public Map<String, Object> save(Integer id, String appId, String name,
                                    BigDecimal price, Integer days, Integer sort, Integer status,
                                    HttpServletRequest request, HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        String adminUsername = (String) session.getAttribute("admin_username");
        String ip = IpUtil.getClientIp(request);

        if (name == null || name.trim().isEmpty()) {
            result.put("code", -1);
            result.put("msg", "套餐名称不能为空");
            return result;
        }
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            result.put("code", -1);
            result.put("msg", "请输入有效价格");
            return result;
        }
        if (days == null || days <= 0) {
            result.put("code", -1);
            result.put("msg", "请输入有效天数");
            return result;
        }

        Plan plan;
        if (id != null && id > 0) {
            var opt = planRepository.findById(id);
            if (opt.isEmpty()) {
                result.put("code", -1);
                result.put("msg", "套餐不存在");
                return result;
            }
            plan = opt.get();
            String beforeValue = plan.toString();
            plan.setName(name);
            plan.setPrice(price);
            plan.setDays(days);
            plan.setSort(sort != null ? sort : 0);
            plan.setStatus(status != null ? status : 1);
            plan.setAppId(appId);
            planRepository.save(plan);
            logService.logAdminOper(adminUsername, ip, "编辑",
                    "编辑套餐: " + name, beforeValue, plan.toString());
        } else {
            plan = new Plan();
            plan.setAppId(appId);
            plan.setName(name);
            plan.setPrice(price);
            plan.setDays(days);
            plan.setSort(sort != null ? sort : 0);
            plan.setStatus(status != null ? status : 1);
            planRepository.save(plan);
            logService.logAdminOper(adminUsername, ip, "新增",
                    "新增套餐: " + name, "", plan.toString());
        }

        result.put("code", 0);
        result.put("msg", "保存成功");
        return result;
    }
}
