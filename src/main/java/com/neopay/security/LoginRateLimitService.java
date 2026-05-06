package com.neopay.security;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * 后台登录限流：单IP 5次密码错误，锁定10分钟
 */
@Service
@RequiredArgsConstructor
public class LoginRateLimitService {

    private final StringRedisTemplate redisTemplate;

    private static final int MAX_ATTEMPTS = 5;
    private static final long LOCK_DURATION = 10;

    public boolean isLocked(String ip) {
        String key = "neopay:login:fail:" + ip;
        String count = redisTemplate.opsForValue().get(key);
        return count != null && Integer.parseInt(count) >= MAX_ATTEMPTS;
    }

    public void recordFail(String ip) {
        String key = "neopay:login:fail:" + ip;
        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1) {
            redisTemplate.expire(key, LOCK_DURATION, TimeUnit.MINUTES);
        }
    }

    public void resetFail(String ip) {
        String key = "neopay:login:fail:" + ip;
        redisTemplate.delete(key);
    }

    public long getRemainingAttempts(String ip) {
        String key = "neopay:login:fail:" + ip;
        String count = redisTemplate.opsForValue().get(key);
        if (count == null) {
            return MAX_ATTEMPTS;
        }
        return Math.max(0, MAX_ATTEMPTS - Integer.parseInt(count));
    }
}
