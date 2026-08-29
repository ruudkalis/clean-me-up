package com.effcode.clean.me.rest.email.submission;

import java.time.Clock;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.effcode.clean.me.rest.email.domain.Email;
import com.effcode.clean.me.rest.email.error.IdempotencyConflictException;
import com.effcode.clean.me.rest.email.persistence.EmailMessage;
import com.effcode.clean.me.rest.email.persistence.EmailMessageRepository;

/**
 * Stores a submitted email before anything is sent.
 *
 * <p>Runs in its own transaction so that the record - and with it the generated
 * message id - is committed even if the subsequent delivery attempt fails. That
 * is what makes a retry able to re-send the payload on its own.
 *
 * <p>When the caller supplies an idempotency key, a repeat of the same request
 * returns the message the first one created instead of storing a second copy.
 */
@Service
public class EmailSubmissionService {

    /** Matches the column width of {@code email_message.idempotency_key}. */
    static final int MAX_IDEMPOTENCY_KEY_LENGTH = 200;

    private static final Logger LOG = LoggerFactory.getLogger(EmailSubmissionService.class);

    private final EmailMessageRepository repository;
    private final MessageIdGenerator messageIdGenerator;
    private final Clock clock;

    public EmailSubmissionService(EmailMessageRepository repository, MessageIdGenerator messageIdGenerator,
            Clock clock) {
        this.repository = repository;
        this.messageIdGenerator = messageIdGenerator;
        this.clock = clock;
    }

    /**
     * Stores the email, or recognises it as a repeat of an earlier submission.
     *
     * <p>A concurrent request carrying the same key loses the race on the unique
     * constraint; the resulting {@code DataIntegrityViolationException} is
     * resolved by the caller through {@link #findByIdempotencyKey(String)}, which
     * needs a fresh transaction - this one is doomed once the insert failed.
     */
    @Transactional
    public SubmissionResult submit(Email email, String idempotencyKey) {
        String key = normalise(idempotencyKey);
        String fingerprint = key == null ? null : EmailFingerprint.of(email);

        if (key != null) {
            Optional<EmailMessage> existing = repository.findByIdempotencyKey(key);
            if (existing.isPresent()) {
                return recognise(existing.get(), key, fingerprint);
            }
        }

        EmailMessage stored = repository
                .saveAndFlush(EmailMessage.pending(messageIdGenerator.nextId(), email, clock.instant(), key,
                        fingerprint));
        LOG.info("Email stored for delivery. messageId={}, recipients={}", stored.getId(),
                stored.getRecipients().size());
        return SubmissionResult.created(stored);
    }

    /** Resolves the winner of a lost race on the idempotency key. */
    @Transactional(readOnly = true)
    public SubmissionResult findByIdempotencyKey(Email email, String idempotencyKey) {
        String key = normalise(idempotencyKey);
        EmailMessage existing = repository.findByIdempotencyKey(key)
                .orElseThrow(() -> new IllegalStateException(
                        "Idempotency key " + key + " conflicted but cannot be found"));
        return recognise(existing, key, EmailFingerprint.of(email));
    }

    private SubmissionResult recognise(EmailMessage existing, String key, String fingerprint) {
        if (fingerprint != null && !fingerprint.equals(existing.getRequestFingerprint())) {
            throw new IdempotencyConflictException(key);
        }
        LOG.info("Repeat submission recognised. idempotencyKey={}, messageId={}", key, existing.getId());
        return SubmissionResult.duplicate(existing);
    }

    private String normalise(String idempotencyKey) {
        if (idempotencyKey == null) {
            return null;
        }
        String trimmed = idempotencyKey.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.length() > MAX_IDEMPOTENCY_KEY_LENGTH) {
            throw new IllegalArgumentException(
                    "Idempotency-Key must not exceed " + MAX_IDEMPOTENCY_KEY_LENGTH + " characters");
        }
        return trimmed;
    }
}
