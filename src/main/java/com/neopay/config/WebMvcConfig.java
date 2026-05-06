package com.neopay.config;

import com.neopay.security.AdminAuthInterceptor;
import com.neopay.security.RateLimitInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final RateLimitInterceptor rateLimitInterceptor;
    private final AdminAuthInterceptor adminAuthInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 全局限流拦截器（API和后台都限流）
        registry.addInterceptor(rateLimitInterceptor)
                .addPathPatterns("/api/**", "/admin/**")
                .excludePathPatterns("/admin/login", "/static/**", "/favicon.ico");

        // 后台登录认证拦截器
        registry.addInterceptor(adminAuthInterceptor)
                .addPathPatterns("/admin/**")
                .excludePathPatterns("/admin/login", "/admin/doLogin", "/static/**", "/favicon.ico");
    }
}
