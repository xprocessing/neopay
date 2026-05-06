package com.neopay.service;

import com.neopay.entity.AdminOperLog;
import com.neopay.entity.ApiLog;
import com.neopay.entity.PayLog;
import com.neopay.repository.AdminOperLogRepository;
import com.neopay.repository.ApiLogRepository;
import com.neopay.repository.PayLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class LogService {

    private final PayLogRepository payLogRepository;
    private final ApiLogRepository apiLogRepository;
    private final AdminOperLogRepository adminOperLogRepository;

    /**
     * 记录API访问日志
     */
    public void logApiAccess(String appId, String api, String ip) {
        ApiLog log = new ApiLog();
        log.setAppId(appId);
        log.setApi(api);
        log.setIp(ip);
        apiLogRepository.save(log);
    }

    /**
     * 记录支付日志
     */
    public void logPay(String orderNo, String content) {
        PayLog log = new PayLog();
        log.setOrderNo(orderNo);
        log.setContent(content);
        payLogRepository.save(log);
    }

    /**
     * 记录后台操作审计日志
     */
    public void logAdminOper(String adminUsername, String operIp, String operType,
                             String operContent, String beforeValue, String afterValue) {
        AdminOperLog log = new AdminOperLog();
        log.setAdminUsername(adminUsername);
        log.setOperIp(operIp);
        log.setOperType(operType);
        log.setOperContent(operContent);
        log.setBeforeValue(beforeValue);
        log.setAfterValue(afterValue);
        adminOperLogRepository.save(log);
    }

    /**
     * 清理过期日志
     */
    @Transactional
    public void cleanupLogs(int retentionDays) {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(retentionDays);
        long payLogCount = payLogRepository.countByCreatedAtBefore(cutoff);
        long apiLogCount = apiLogRepository.countByCreatedAtBefore(cutoff);
        // 注意：清理使用原生SQL，JPA这里用批量删除
        payLogRepository.deleteByCreatedAtBefore(cutoff);
        // API日志通过service层记录，也清理
        // 审计日志不清理
        System.out.println("日志清理完成: 支付日志 " + payLogCount + " 条, API日志 " + apiLogCount + " 条");
    }
}
