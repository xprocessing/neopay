package com.neopay.controller.admin;

import com.neopay.entity.UserVip;
import com.neopay.repository.UserVipRepository;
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

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/admin/vip")
@RequiredArgsConstructor
public class VipAdminController {

    private final UserVipRepository userVipRepository;
    private final VipService vipService;
    private final LogService logService;

    @GetMapping("/list")
    public String list(@RequestParam(defaultValue = "1") int page,
                       @RequestParam(defaultValue = "20") int size,
                       String userId, String appId, Model model) {
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "id"));
        Page<UserVip> vipPage = userVipRepository.findAll(pageable);

        model.addAttribute("vips", vipPage.getContent());
        model.addAttribute("page", page);
        model.addAttribute("totalPages", vipPage.getTotalPages());
        model.addAttribute("totalItems", vipPage.getTotalElements());
        return "admin/vip_list";
    }

    @PostMapping("/renew")
    @ResponseBody
    public Map<String, Object> renew(String appId, String userId, int days,
                                     HttpServletRequest request, HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        String adminUsername = (String) session.getAttribute("admin_username");
        String ip = IpUtil.getClientIp(request);

        if (appId == null || userId == null || days <= 0) {
            result.put("code", -1);
            result.put("msg", "参数错误");
            return result;
        }

        UserVip vip = vipService.renewVip(appId, userId, days);
        logService.logAdminOper(adminUsername, ip, "修改",
                "手动续费: " + userId + " +" + days + "天", "", vip.toString());

        result.put("code", 0);
        result.put("msg", "续费成功");
        return result;
    }

    @PostMapping("/updateExpire")
    @ResponseBody
    public Map<String, Object> updateExpire(String appId, String userId, String expireTime,
                                            HttpServletRequest request, HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        String adminUsername = (String) session.getAttribute("admin_username");
        String ip = IpUtil.getClientIp(request);

        if (appId == null || userId == null || expireTime == null) {
            result.put("code", -1);
            result.put("msg", "参数错误");
            return result;
        }

        LocalDateTime expire = LocalDateTime.parse(expireTime.replace(" ", "T"));
        UserVip vip = vipService.updateExpireTime(appId, userId, expire);
        logService.logAdminOper(adminUsername, ip, "修改",
                "修改会员到期时间: " + userId, "", vip.toString());

        result.put("code", 0);
        result.put("msg", "修改成功");
        return result;
    }
}
