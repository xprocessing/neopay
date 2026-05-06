package com.neopay.config;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 全局安全响应头过滤器
 */
@Component
@WebFilter(urlPatterns = "/*")
public class SecurityHeaderFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response,
                         FilterChain chain) throws IOException, ServletException {
        HttpServletResponse resp = (HttpServletResponse) response;

        // HSTS
        resp.setHeader("Strict-Transport-Security", "max-age=31536000; includeSubDomains");
        // CSP 内容安全策略
        resp.setHeader("Content-Security-Policy",
                "default-src 'self'; script-src 'self' 'unsafe-inline' https://cdn.jsdelivr.net; " +
                "style-src 'self' 'unsafe-inline' https://cdn.jsdelivr.net; " +
                "img-src 'self' data:; font-src 'self' https://cdn.jsdelivr.net");
        // XSS 保护
        resp.setHeader("X-XSS-Protection", "1; mode=block");
        // 防止 MIME 类型嗅探
        resp.setHeader("X-Content-Type-Options", "nosniff");
        // 点击劫持防护
        resp.setHeader("X-Frame-Options", "DENY");
        // 禁用自动探测缓存
        resp.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");

        chain.doFilter(request, response);
    }
}
