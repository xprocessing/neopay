package com.neopay.scheduler;

import com.neopay.repository.SystemConfigRepository;
import com.neopay.service.LogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class LogCleanupTask {

    private final LogService logService;
    private final SystemConfigRepository systemConfigRepository;

    /**
     * 每日凌晨2点自动执行日志清理
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void cleanupLogs() {
        log.info("开始执行定时日志清理任务...");
        try {
            int retentionDays = systemConfigRepository.findByConfigKey("log_retention_days")
                    .map(config -> {
                        try {
                            return Integer.parseInt(config.getConfigValue());
                        } catch (NumberFormatException e) {
                            return 30;
                        }
                    })
                    .orElse(30);

            logService.cleanupLogs(retentionDays);
            log.info("定时日志清理任务完成，保留天数: {}", retentionDays);
        } catch (Exception e) {
            log.error("定时日志清理任务失败", e);
        }
    }
}
