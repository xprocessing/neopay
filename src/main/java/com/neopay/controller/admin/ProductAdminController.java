package com.neopay.controller.admin;

import com.neopay.entity.Admin;
import com.neopay.entity.Product;
import com.neopay.repository.ProductRepository;
import com.neopay.service.LogService;
import com.neopay.service.ProductService;
import com.neopay.util.IpUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/admin/product")
@RequiredArgsConstructor
public class ProductAdminController {

    private final ProductService productService;
    private final ProductRepository productRepository;
    private final LogService logService;

    @GetMapping("/list")
    public String list(Model model) {
        model.addAttribute("products", productService.findAll());
        return "admin/product_list";
    }

    @GetMapping("/add")
    public String addPage() {
        return "admin/product_edit";
    }

    @GetMapping("/edit/{id}")
    public String editPage(@PathVariable Integer id, Model model) {
        productService.findById(id).ifPresent(p -> model.addAttribute("product", p));
        return "admin/product_edit";
    }

    @PostMapping("/save")
    @ResponseBody
    public Map<String, Object> save(Integer id, String name, String logo, Integer status,
                                    HttpServletRequest request, HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        String adminUsername = (String) session.getAttribute("admin_username");
        String ip = IpUtil.getClientIp(request);

        if (name == null || name.trim().isEmpty()) {
            result.put("code", -1);
            result.put("msg", "产品名称不能为空");
            return result;
        }

        if (id != null && id > 0) {
            // 编辑
            var opt = productService.findById(id);
            if (opt.isEmpty()) {
                result.put("code", -1);
                result.put("msg", "产品不存在");
                return result;
            }
            Product product = opt.get();
            String beforeValue = product.toString();
            product.setName(name);
            product.setLogo(logo != null ? logo : "");
            product.setStatus(status != null ? status : 1);
            productService.updateProduct(product);
            logService.logAdminOper(adminUsername, ip, "编辑",
                    "编辑产品: " + name, beforeValue, product.toString());
        } else {
            // 新增
            Product product = productService.createProduct(name, logo, status);
            logService.logAdminOper(adminUsername, ip, "新增",
                    "新增产品: " + name, "", product.toString());
        }

        result.put("code", 0);
        result.put("msg", "保存成功");
        return result;
    }

    @PostMapping("/toggleStatus")
    @ResponseBody
    public Map<String, Object> toggleStatus(Integer id, HttpServletRequest request,
                                            HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        String adminUsername = (String) session.getAttribute("admin_username");
        String ip = IpUtil.getClientIp(request);

        var opt = productService.findById(id);
        if (opt.isEmpty()) {
            result.put("code", -1);
            result.put("msg", "产品不存在");
            return result;
        }

        Product product = opt.get();
        String beforeValue = product.toString();
        product.setStatus(product.getStatus() == 1 ? 0 : 1);
        productService.updateProduct(product);
        logService.logAdminOper(adminUsername, ip, "修改",
                "切换产品状态: " + product.getName(), beforeValue, product.toString());

        result.put("code", 0);
        result.put("msg", "操作成功");
        return result;
    }
}
