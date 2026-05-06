package com.neopay.security;

import com.neopay.util.IpUtil;
import com.neopay.util.ResponseUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.concurrent.TimeUnit;

/**
 * 接口限流中间件 - 单IP每秒最大5次请求
 * 支持 Redis 宕机降级（放行所有请求，避免生产环境崩溃）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RateLimitInterceptor implements HandlerInterceptor {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    private static final int DEFAULT_LIMIT = 5;
    private static final int LOGIN_LIMIT = 3;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                             Object handler) throws Exception {
        String ip = IpUtil.getClientIp(request);
        String requestUri = request.getRequestURI();

        int limit = requestUri.contains("/admin/login") ? LOGIN_LIMIT : DEFAULT_LIMIT;

        try {
            String key = "neopay:ratelimit:" + ip;
            Long count = redisTemplate.opsForValue().increment(key);

            if (count == null) {
                count = 1L;
            }

            if (count == 1) {
                redisTemplate.expire(key, 1, TimeUnit.SECONDS);
            }

            if (count > limit) {
                response.setContentType("application/json;charset=UTF-8");
                response.setStatus(429);
                String json = objectMapper.writeValueAsString(
                        ResponseUtil.fail(5000, "请求过于频繁，请稍后再试"));
                response.getWriter().write(json);
                return false;
            }
        } catch (Exception e) {
            log.warn("Redis不可用，限流失效: {}", e.getMessage());
            // Redis宕机时放行请求，避免服务不可用
        }

        return true;
    }
}
