package com.effcode.clean.me.rest.config;

import com.effcode.clean.me.rest.service.EmailStatusStore;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration
public class EmailStatusCleanupConfig {
    private final EmailStatusStore statusStore;

    public EmailStatusCleanupConfig(EmailStatusStore statusStore) {
        this.statusStore = statusStore;
    }

    @Scheduled(cron = "${email.status.cleanup-cron:0 0 0 * * *}")
    void cleanupExpiredStatuses() {
        statusStore.cleanupExpired();
    }
}
