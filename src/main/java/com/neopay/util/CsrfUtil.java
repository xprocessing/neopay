package com.neopay.util;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.UUID;

/**
 * CSRF 防护工具（用于后台管理页面）
 */
public class CsrfUtil {

    private static final String CSRF_TOKEN_KEY = "csrf_token";

    /**
     * 生成并保存CSRF Token到Session
     */
    public static String generateAndSaveToken(HttpSession session) {
        String token = UUID.randomUUID().toString().replace("-", "");
        session.setAttribute(CSRF_TOKEN_KEY, token);
        return token;
    }

    /**
     * 从Session获取CSRF Token
     */
    public static String getToken(HttpSession session) {
        return (String) session.getAttribute(CSRF_TOKEN_KEY);
    }

    /**
     * 校验CSRF Token
     */
    public static boolean validateToken(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return false;
        }
        String sessionToken = (String) session.getAttribute(CSRF_TOKEN_KEY);
        String requestToken = request.getParameter("_csrf");
        if (requestToken == null) {
            requestToken = request.getHeader("X-CSRF-TOKEN");
        }
        return sessionToken != null && sessionToken.equals(requestToken);
    }
}
