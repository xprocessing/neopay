package com.neopay.controller.admin;

import com.neopay.entity.PayConfig;
import com.neopay.repository.PayConfigRepository;
import com.neopay.service.LogService;
import com.neopay.util.AesUtil;
import com.neopay.util.IpUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Controller
@RequestMapping("/admin/pay")
@RequiredArgsConstructor
public class PayConfigAdminController {

    private final PayConfigRepository payConfigRepository;
    private final LogService logService;

    @GetMapping("/config")
    public String configPage(Model model) {
        Optional<PayConfig> wechat = payConfigRepository.findByPayCode("wechat");
        Optional<PayConfig> alipay = payConfigRepository.findByPayCode("alipay");

        model.addAttribute("wechatConfig", wechat.orElse(null));
        model.addAttribute("alipayConfig", alipay.orElse(null));
        return "admin/pay_config";
    }

    @PostMapping("/save")
    @ResponseBody
    public Map<String, Object> save(String payCode, String configJson, Integer status,
                                    HttpServletRequest request, HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        String adminUsername = (String) session.getAttribute("admin_username");
        String ip = IpUtil.getClientIp(request);

        if (payCode == null || configJson == null) {
            result.put("code", -1);
            result.put("msg", "参数错误");
            return result;
        }

        // AES-256加密存储
        String encrypted = AesUtil.encrypt(configJson);

        PayConfig config = payConfigRepository.findByPayCode(payCode)
                .orElseGet(() -> {
                    PayConfig pc = new PayConfig();
                    pc.setPayCode(payCode);
                    return pc;
                });

        String beforeValue = config.getConfig();
        config.setConfig(encrypted);
        if (status != null) {
            config.setStatus(status);
        }
        payConfigRepository.save(config);

        logService.logAdminOper(adminUsername, ip, "编辑",
                "修改支付配置: " + payCode, beforeValue, "AES加密存储");

        result.put("code", 0);
        result.put("msg", "保存成功");
        return result;
    }
}
