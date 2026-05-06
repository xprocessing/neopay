package com.neopay.controller.admin;

import com.neopay.entity.Admin;
import com.neopay.repository.AdminRepository;
import com.neopay.security.LoginRateLimitService;
import com.neopay.util.IpUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class LoginController {

    private final AdminRepository adminRepository;
    private final LoginRateLimitService loginRateLimitService;
    private final BCryptPasswordEncoder passwordEncoder;

    @GetMapping("/login")
    public String loginPage() {
        return "admin/login";
    }

    @PostMapping("/doLogin")
    @ResponseBody
    public Map<String, Object> doLogin(String username, String password,
                                       HttpServletRequest request, HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        String ip = IpUtil.getClientIp(request);

        // 检查登录限流
        if (loginRateLimitService.isLocked(ip)) {
            result.put("code", -1);
            result.put("msg", "登录失败次数过多，请10分钟后再试");
            return result;
        }

        if (username == null || password == null) {
            result.put("code", -1);
            result.put("msg", "请输入账号和密码");
            return result;
        }

        var adminOpt = adminRepository.findByUsername(username);
        if (adminOpt.isEmpty() || !passwordEncoder.matches(password, adminOpt.get().getPassword())) {
            loginRateLimitService.recordFail(ip);
            result.put("code", -1);
            result.put("msg", "账号或密码错误，剩余尝试次数: "
                    + loginRateLimitService.getRemainingAttempts(ip));
            return result;
        }

        Admin admin = adminOpt.get();
        // 登录成功，重置限流
        loginRateLimitService.resetFail(ip);

        // 更新最后登录信息
        admin.setLastLoginIp(ip);
        admin.setLastLoginTime(LocalDateTime.now());
        adminRepository.save(admin);

        // 保存会话
        session.setAttribute("admin_user", admin);
        session.setAttribute("admin_username", admin.getUsername());

        result.put("code", 0);
        result.put("msg", "登录成功");
        return result;
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/admin/login";
    }
}
