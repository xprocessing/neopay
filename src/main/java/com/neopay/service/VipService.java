package com.neopay.service;

import com.neopay.entity.UserVip;
import com.neopay.repository.UserVipRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class VipService {

    private final UserVipRepository userVipRepository;

    /**
     * 查询用户会员状态
     */
    public Optional<UserVip> findVip(String appId, String userId) {
        return userVipRepository.findByAppIdAndUserId(appId, userId);
    }

    /**
     * 检查用户是否为会员
     */
    public boolean isVip(String appId, String userId) {
        return userVipRepository.findByAppIdAndUserId(appId, userId)
                .map(vip -> vip.getExpireTime().isAfter(LocalDateTime.now()))
                .orElse(false);
    }

    /**
     * 获取剩余天数
     */
    public long getRemainingDays(String appId, String userId) {
        return userVipRepository.findByAppIdAndUserId(appId, userId)
                .map(vip -> {
                    long diff = vip.getExpireTime().toLocalDate().toEpochDay()
                            - LocalDateTime.now().toLocalDate().toEpochDay();
                    return Math.max(0, diff);
                })
                .orElse(0L);
    }

    /**
     * 添加/续费会员（幂等叠加）
     */
    @Transactional
    public UserVip renewVip(String appId, String userId, int days) {
        Optional<UserVip> existingVip = userVipRepository.findByAppIdAndUserId(appId, userId);

        UserVip vip;
        if (existingVip.isPresent()) {
            vip = existingVip.get();
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime baseTime = vip.getExpireTime().isAfter(now) ? vip.getExpireTime() : now;
            vip.setExpireTime(baseTime.plusDays(days));
        } else {
            vip = new UserVip();
            vip.setAppId(appId);
            vip.setUserId(userId);
            vip.setExpireTime(LocalDateTime.now().plusDays(days));
        }

        return userVipRepository.save(vip);
    }

    /**
     * 手动修改会员到期时间
     */
    @Transactional
    public UserVip updateExpireTime(String appId, String userId, LocalDateTime expireTime) {
        UserVip vip = userVipRepository.findByAppIdAndUserId(appId, userId)
                .orElseGet(() -> {
                    UserVip newVip = new UserVip();
                    newVip.setAppId(appId);
                    newVip.setUserId(userId);
                    return newVip;
                });
        vip.setExpireTime(expireTime);
        return userVipRepository.save(vip);
    }
}
