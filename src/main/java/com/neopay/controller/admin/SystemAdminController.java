package com.neopay.controller.admin;

import com.neopay.entity.SystemConfig;
import com.neopay.repository.SystemConfigRepository;
import com.neopay.service.LogService;
import com.neopay.util.IpUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin/system")
@RequiredArgsConstructor
public class SystemAdminController {

    private final SystemConfigRepository systemConfigRepository;
    private final LogService logService;
    private static final String[] CONFIG_KEYS = {
            "site_name", "site_copyright", "domain",
            "log_retention_days", "api_limit_num"
    };

    @GetMapping("/setting")
    public String settingPage(Model model) {
        List<SystemConfig> configs = systemConfigRepository.findAll();
        Map<String, String> configMap = new HashMap<>();
        for (SystemConfig config : configs) {
            configMap.put(config.getConfigKey(), config.getConfigValue());
        }
        model.addAttribute("configs", configMap);
        return "admin/system_setting";
    }

    @PostMapping("/save")
    @ResponseBody
    public Map<String, Object> save(String siteName, String siteCopyright, String domain,
                                    Integer logRetentionDays, Integer apiLimitNum,
                                    HttpServletRequest request, HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        String adminUsername = (String) session.getAttribute("admin_username");
        String ip = IpUtil.getClientIp(request);

        saveConfig("site_name", siteName);
        saveConfig("site_copyright", siteCopyright);
        saveConfig("domain", domain);
        saveConfig("log_retention_days", String.valueOf(logRetentionDays != null ? logRetentionDays : 30));
        saveConfig("api_limit_num", String.valueOf(apiLimitNum != null ? apiLimitNum : 5));

        logService.logAdminOper(adminUsername, ip, "编辑",
                "修改系统配置", "", "site_name=" + siteName);

        result.put("code", 0);
        result.put("msg", "保存成功");
        return result;
    }

    private void saveConfig(String key, String value) {
        if (value == null) return;
        SystemConfig config = systemConfigRepository.findByConfigKey(key)
                .orElseGet(() -> {
                    SystemConfig sc = new SystemConfig();
                    sc.setConfigKey(key);
                    return sc;
                });
        config.setConfigValue(value);
        systemConfigRepository.save(config);
    }
}
