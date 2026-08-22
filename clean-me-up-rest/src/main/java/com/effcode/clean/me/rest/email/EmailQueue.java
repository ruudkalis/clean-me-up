package com.effcode.clean.me.rest.email;

import com.effcode.clean.me.rest.exception.EmailQueueFullException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;

@Component
public class EmailQueue {

    private static final Logger log = LoggerFactory.getLogger(EmailQueue.class);
    private final ThreadPoolTaskExecutor executor;
    private final EmailSender emailSender;
    private final RetryTemplate emailRetryTemplate;
    private final EmailDeliveryFailureHandler failureHandler;

    public EmailQueue(
            @Qualifier("emailTaskExecutor") ThreadPoolTaskExecutor emailTaskExecutor,
            EmailSender emailSender,
            RetryTemplate emailRetryTemplate,
            EmailDeliveryFailureHandler failureHandler) {
        this.executor = emailTaskExecutor;
        this.emailSender = emailSender;
        this.emailRetryTemplate = emailRetryTemplate;
        this.failureHandler = failureHandler;
    }

    public void submit(LegacyEmailPayload payload) {
        try {
            executor.execute(() -> send(payload));
        } catch (TaskRejectedException exception) {
            throw new EmailQueueFullException(exception);
        }
    }

    private void send(LegacyEmailPayload payload) {
        // Retry backoff waits on this bounded executor's worker thread. This preserves local
        // backpressure, but prolonged downstream failures reduce the available delivery throughput.
        emailRetryTemplate.execute(context -> {
            if (context.getRetryCount() > 0) {
                log.warn("Retrying email delivery; attempt {} for {} receiver(s)",
                        context.getRetryCount() + 1, payload.receivers().size());
            }
            emailSender.send(payload);
            return null;
        }, context -> {
            failureHandler.deliveryExhausted(
                    payload,
                    context.getRetryCount(),
                    context.getLastThrowable());
            return null;
        });
    }
}
