package com.effcode.clean.me.rest.email.delivery;

import java.time.Clock;
import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.effcode.clean.me.rest.email.config.RetryProperties;
import com.effcode.clean.me.rest.email.transport.SmtpEmailSender;
import com.effcode.clean.me.rest.email.error.EmailAlreadyDeliveredException;
import com.effcode.clean.me.rest.email.error.EmailDeliveryException;
import com.effcode.clean.me.rest.email.error.EmailNotFoundException;
import com.effcode.clean.me.rest.email.domain.DeliveryStatus;
import com.effcode.clean.me.rest.email.persistence.EmailMessage;
import com.effcode.clean.me.rest.email.persistence.EmailMessageRepository;

/**
 * Performs a single delivery attempt for an already stored email.
 *
 * <p>Used both for the first attempt and by {@link EmailRetryScheduler}: a retry
 * repeats <em>only</em> the sending step, reusing the persisted payload. The
 * method never propagates a transport failure - it records the failed attempt
 * and schedules the next one - so that one bad message cannot abort a batch.
 */
@Service
public class EmailDeliveryService {

    private static final Logger LOG = LoggerFactory.getLogger(EmailDeliveryService.class);

    private final EmailMessageRepository repository;
    private final SmtpEmailSender sender;
    private final RetryProperties retryProperties;
    private final Clock clock;

    public EmailDeliveryService(EmailMessageRepository repository, SmtpEmailSender sender,
            RetryProperties retryProperties, Clock clock) {
        this.repository = repository;
        this.sender = sender;
        this.retryProperties = retryProperties;
        this.clock = clock;
    }

    @Transactional
    public EmailMessage attemptDelivery(String messageId) {
        EmailMessage message = repository.findById(messageId)
                .orElseThrow(() -> new EmailNotFoundException(messageId));
        return attemptDelivery(message);
    }

    /**
     * Makes a message due again so it can be sent once more - used by the manual
     * retry endpoint, for messages that already gave up.
     *
     * @throws EmailAlreadyDeliveredException if the email was delivered already
     */
    @Transactional
    public EmailMessage reopen(String messageId) {
        EmailMessage message = repository.findById(messageId)
                .orElseThrow(() -> new EmailNotFoundException(messageId));
        if (message.getStatus() == DeliveryStatus.SENT) {
            throw new EmailAlreadyDeliveredException(messageId);
        }
        message.reopen(clock.instant());
        LOG.info("Email reopened for another attempt. messageId={}, attempts so far={}", messageId,
                message.getAttempts());
        return repository.save(message);
    }

    /** Package private: the transaction is owned by the public entry point above. */
    EmailMessage attemptDelivery(EmailMessage message) {
        if (message.getStatus() == DeliveryStatus.SENT) {
            // Idempotent: a concurrent sweep may have delivered it already.
            return message;
        }

        Instant now = clock.instant();
        try {
            sender.send(message.toEmail());
            message.markSent(now);
            LOG.info("Email delivered. messageId={}, attempt={}", message.getId(), message.getAttempts());
        } catch (EmailDeliveryException failure) {
            Instant nextAttemptAt = now.plus(retryProperties.backoffAfter(message.getAttempts() + 1));
            message.markAttemptFailed(rootCauseMessage(failure), now, nextAttemptAt,
                    retryProperties.getMaxAttempts());
            if (message.isSettled()) {
                LOG.error("Email gave up after {} attempts. messageId={}", message.getAttempts(), message.getId());
            } else {
                LOG.warn("Email delivery attempt {} failed, retrying at {}. messageId={}", message.getAttempts(),
                        message.getNextAttemptAt(), message.getId());
            }
        }
        return repository.save(message);
    }

    private String rootCauseMessage(Throwable throwable) {
        Throwable cause = throwable;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause.getClass().getSimpleName() + ": " + cause.getMessage();
    }
}
