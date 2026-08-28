package com.effcode.clean.me.rest.email.delivery;

import java.time.Clock;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.effcode.clean.me.rest.email.config.RetryProperties;
import com.effcode.clean.me.rest.email.domain.DeliveryStatus;
import com.effcode.clean.me.rest.email.persistence.EmailMessage;
import com.effcode.clean.me.rest.email.persistence.EmailMessageRepository;

/**
 * Re-sends emails whose previous attempt failed.
 *
 * <p>Only the sending is repeated - the payload comes from the database, so the
 * client never has to submit the email again. Each message is delivered in its
 * own transaction so that one poisonous message cannot spoil the whole sweep.
 */
@Component
@ConditionalOnProperty(prefix = "email.retry", name = "enabled", havingValue = "true", matchIfMissing = true)
public class EmailRetryScheduler {

    private static final Logger LOG = LoggerFactory.getLogger(EmailRetryScheduler.class);

    private final EmailMessageRepository repository;
    private final EmailDeliveryService deliveryService;
    private final RetryProperties retryProperties;
    private final Clock clock;

    public EmailRetryScheduler(EmailMessageRepository repository, EmailDeliveryService deliveryService,
            RetryProperties retryProperties, Clock clock) {
        this.repository = repository;
        this.deliveryService = deliveryService;
        this.retryProperties = retryProperties;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${email.retry.scan-interval-ms:30000}",
            initialDelayString = "${email.retry.initial-scan-delay-ms:10000}")
    public void retryDueMessages() {
        List<EmailMessage> due = repository.findDueForRetry(DeliveryStatus.PENDING, clock.instant(),
                PageRequest.of(0, retryProperties.getBatchSize()));
        if (due.isEmpty()) {
            return;
        }

        LOG.info("Retrying {} pending email(s)", due.size());
        for (EmailMessage message : due) {
            try {
                deliveryService.attemptDelivery(message.getId());
            } catch (RuntimeException failure) {
                // Another instance may have picked the same message up - keep sweeping.
                LOG.warn("Retry of messageId={} could not be completed: {}", message.getId(),
                        failure.getMessage());
            }
        }
    }
}
