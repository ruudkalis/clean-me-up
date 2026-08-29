package com.effcode.clean.me.rest.email.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.effcode.clean.me.rest.email.delivery.EmailDeliveryService;
import com.effcode.clean.me.rest.email.domain.Email;
import com.effcode.clean.me.rest.email.domain.EmailReceipt;
import com.effcode.clean.me.rest.email.domain.EmailStatus;
import com.effcode.clean.me.rest.email.error.EmailNotFoundException;
import com.effcode.clean.me.rest.email.persistence.EmailMessage;
import com.effcode.clean.me.rest.email.persistence.EmailMessageRepository;
import com.effcode.clean.me.rest.email.submission.EmailSubmissionService;
import com.effcode.clean.me.rest.email.submission.SubmissionResult;

/**
 * Orchestrates the two steps of sending an email: store it durably, then try to
 * deliver it. Each step has its own transaction, which is what allows a later
 * retry to repeat the delivery alone.
 */
@Service
public class DefaultEmailService implements EmailService {

    private final EmailSubmissionService submissionService;
    private final EmailDeliveryService deliveryService;
    private final EmailMessageRepository repository;

    public DefaultEmailService(EmailSubmissionService submissionService, EmailDeliveryService deliveryService,
            EmailMessageRepository repository) {
        this.submissionService = submissionService;
        this.deliveryService = deliveryService;
        this.repository = repository;
    }

    @Override
    public EmailReceipt send(Email email, String idempotencyKey) {
        SubmissionResult submission = store(email, idempotencyKey);
        if (submission.isDuplicate()) {
            // The first request already sent (or scheduled) this email.
            EmailMessage known = submission.getMessage();
            return new EmailReceipt(known.getId(), known.getStatus(), true);
        }

        EmailMessage attempted = deliveryService.attemptDelivery(submission.getMessage().getId());
        return new EmailReceipt(attempted.getId(), attempted.getStatus(), false);
    }

    @Override
    @Transactional(readOnly = true)
    public EmailStatus status(String messageId) {
        return repository.findById(messageId)
                .map(DefaultEmailService::toStatus)
                .orElseThrow(() -> new EmailNotFoundException(messageId));
    }

    @Override
    public EmailStatus retry(String messageId) {
        deliveryService.reopen(messageId);
        return toStatus(deliveryService.attemptDelivery(messageId));
    }

    /**
     * Two requests carrying the same idempotency key can pass the lookup at the
     * same time; the loser fails on the unique constraint. Its transaction is
     * doomed at that point, so the winner is read back in a fresh one.
     */
    private SubmissionResult store(Email email, String idempotencyKey) {
        try {
            return submissionService.submit(email, idempotencyKey);
        } catch (DataIntegrityViolationException race) {
            return submissionService.findByIdempotencyKey(email, idempotencyKey);
        }
    }

    private static EmailStatus toStatus(EmailMessage message) {
        return EmailStatus.builder()
                .messageId(message.getId())
                .status(message.getStatus())
                .attempts(message.getAttempts())
                .createdAt(message.getCreatedAt())
                .updatedAt(message.getUpdatedAt())
                .nextAttemptAt(message.getNextAttemptAt())
                .lastError(message.getLastError())
                .build();
    }
}
