package com.neopay.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * 后台登录限流：单IP 5次密码错误，锁定10分钟
 * 支持 Redis 宕机降级（允许通过）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LoginRateLimitService {

    private final StringRedisTemplate redisTemplate;

    private static final int MAX_ATTEMPTS = 5;
    private static final long LOCK_DURATION = 10;

    public boolean isLocked(String ip) {
        try {
            String key = "neopay:login:fail:" + ip;
            String count = redisTemplate.opsForValue().get(key);
            return count != null && Integer.parseInt(count) >= MAX_ATTEMPTS;
        } catch (Exception e) {
            log.warn("Redis不可用，登录限流失效: {}", e.getMessage());
            return false; // Redis宕机时放行
        }
    }

    public void recordFail(String ip) {
        try {
            String key = "neopay:login:fail:" + ip;
            Long count = redisTemplate.opsForValue().increment(key);
            if (count != null && count == 1) {
                redisTemplate.expire(key, LOCK_DURATION, TimeUnit.MINUTES);
            }
        } catch (Exception e) {
            log.warn("Redis不可用，无法记录登录失败: {}", e.getMessage());
        }
    }

    public void resetFail(String ip) {
        try {
            String key = "neopay:login:fail:" + ip;
            redisTemplate.delete(key);
        } catch (Exception e) {
            log.warn("Redis不可用，无法重置登录限流: {}", e.getMessage());
        }
    }

    public long getRemainingAttempts(String ip) {
        try {
            String key = "neopay:login:fail:" + ip;
            String count = redisTemplate.opsForValue().get(key);
            if (count == null) {
                return MAX_ATTEMPTS;
            }
            return Math.max(0, MAX_ATTEMPTS - Integer.parseInt(count));
        } catch (Exception e) {
            return MAX_ATTEMPTS;
        }
    }
}
