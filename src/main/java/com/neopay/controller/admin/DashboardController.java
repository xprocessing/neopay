package com.neopay.controller.admin;

import com.neopay.service.StatService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class DashboardController {

    private final StatService statService;

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAllAttributes(statService.getDashboardStats());
        return "admin/dashboard";
    }
}
