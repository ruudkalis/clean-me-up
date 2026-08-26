package com.effcode.clean.me.rest.config;

import com.effcode.clean.me.support.SmtpHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
public class SmtpConfig {

    @Bean
    SmtpHandler smtpHandler() {
        return new SmtpHandler();
    }

    @Bean
    ThreadPoolTaskExecutor emailExecutor(
            @Value("${email.executor.workers}") int workers,
            @Value("${email.executor.queue-capacity}") int queueCapacity,
            @Value("${email.executor.shutdown-await-seconds}") int shutdownAwaitSeconds) {
        var executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(workers);
        executor.setMaxPoolSize(workers);
        executor.setQueueCapacity(queueCapacity);
        executor.setThreadNamePrefix("email-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(shutdownAwaitSeconds);
        return executor;
    }
}
