package com.effcode.clean.me.rest.email.persistence;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import javax.persistence.CollectionTable;
import javax.persistence.Column;
import javax.persistence.ElementCollection;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.Id;
import javax.persistence.Index;
import javax.persistence.JoinColumn;
import javax.persistence.Lob;
import javax.persistence.OrderColumn;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;
import javax.persistence.Version;

import com.effcode.clean.me.rest.email.domain.DeliveryStatus;
import com.effcode.clean.me.rest.email.domain.Email;

/**
 * Durable record of a submitted email - the outbox of the service.
 *
 * <p>The payload is stored before the first delivery attempt, so a failed
 * attempt never loses the email: a retry re-sends the stored payload instead of
 * asking the client to submit it again. The {@link Version} column guards
 * against two instances retrying the same message concurrently.
 */
@Entity
@Table(name = "email_message",
        indexes = { @Index(name = "idx_email_message_retry", columnList = "status,next_attempt_at") },
        uniqueConstraints = { @UniqueConstraint(name = "uk_email_message_idempotency_key",
                columnNames = "idempotency_key") })
public class EmailMessage {

    private static final int MAX_ERROR_LENGTH = 500;

    @Id
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    private String id;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "email_message_recipient",
            joinColumns = @JoinColumn(name = "email_message_id", nullable = false))
    @OrderColumn(name = "position")
    @Column(name = "address", nullable = false)
    private List<String> recipients = new ArrayList<>();

    @Column(name = "subject", nullable = false, length = 255)
    private String subject;

    @Lob
    @Column(name = "content", nullable = false)
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private DeliveryStatus status;

    @Column(name = "attempts", nullable = false)
    private int attempts;

    @Column(name = "last_error", length = MAX_ERROR_LENGTH)
    private String lastError;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /** When the next delivery attempt is due; {@code null} once the message is settled. */
    @Column(name = "next_attempt_at")
    private Instant nextAttemptAt;

    /** Client supplied de-duplication key; {@code null} when the caller sent none. */
    @Column(name = "idempotency_key", length = 200)
    private String idempotencyKey;

    /** Hash of the payload the key was first used with, to detect key reuse. */
    @Column(name = "request_fingerprint", length = 64)
    private String requestFingerprint;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    protected EmailMessage() {
        // for JPA
    }

    /** Creates a message that is persisted as due for immediate delivery. */
    public static EmailMessage pending(String id, Email email, Instant now) {
        return pending(id, email, now, null, null);
    }

    /** Creates a message tied to the idempotency key the caller submitted it with. */
    public static EmailMessage pending(String id, Email email, Instant now, String idempotencyKey,
            String requestFingerprint) {
        EmailMessage message = new EmailMessage();
        message.idempotencyKey = idempotencyKey;
        message.requestFingerprint = requestFingerprint;
        message.id = Objects.requireNonNull(id, "id must not be null");
        message.recipients = new ArrayList<>(email.getRecipients());
        message.subject = email.getSubject();
        message.content = email.getContent();
        message.status = DeliveryStatus.PENDING;
        message.attempts = 0;
        message.createdAt = now;
        message.updatedAt = now;
        message.nextAttemptAt = now;
        return message;
    }

    /** Rebuilds the domain model from the stored payload, ready to be re-sent. */
    public Email toEmail() {
        return Email.builder()
                .recipients(recipients)
                .subject(subject)
                .content(content)
                .build();
    }

    public void markSent(Instant now) {
        this.attempts++;
        this.status = DeliveryStatus.SENT;
        this.lastError = null;
        this.nextAttemptAt = null;
        this.updatedAt = now;
    }

    /**
     * Records a failed attempt. The message stays {@link DeliveryStatus#PENDING}
     * (and therefore retryable) until the attempt budget is exhausted.
     */
    public void markAttemptFailed(String reason, Instant now, Instant nextAttemptAt, int maxAttempts) {
        this.attempts++;
        this.lastError = truncate(reason);
        this.updatedAt = now;
        if (this.attempts >= maxAttempts) {
            this.status = DeliveryStatus.FAILED;
            this.nextAttemptAt = null;
        } else {
            this.status = DeliveryStatus.PENDING;
            this.nextAttemptAt = nextAttemptAt;
        }
    }

    /**
     * Makes a settled or waiting message due again, granting it one more attempt
     * now. The attempt counter is kept, so a message that had already exhausted
     * its budget settles back to {@link DeliveryStatus#FAILED} if this attempt
     * fails too.
     */
    public void reopen(Instant now) {
        this.status = DeliveryStatus.PENDING;
        this.nextAttemptAt = now;
        this.updatedAt = now;
    }

    public boolean isSettled() {
        return status == DeliveryStatus.SENT || status == DeliveryStatus.FAILED;
    }

    public String getId() {
        return id;
    }

    public List<String> getRecipients() {
        return Collections.unmodifiableList(recipients);
    }

    public String getSubject() {
        return subject;
    }

    public String getContent() {
        return content;
    }

    public DeliveryStatus getStatus() {
        return status;
    }

    public int getAttempts() {
        return attempts;
    }

    public String getLastError() {
        return lastError;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getNextAttemptAt() {
        return nextAttemptAt;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public String getRequestFingerprint() {
        return requestFingerprint;
    }

    private static String truncate(String reason) {
        if (reason == null) {
            return null;
        }
        return reason.length() <= MAX_ERROR_LENGTH ? reason : reason.substring(0, MAX_ERROR_LENGTH);
    }

    /** Deliberately free of recipients and content, which may hold personal data. */
    @Override
    public String toString() {
        return "EmailMessage [id=" + id + ", status=" + status + ", attempts=" + attempts + ", recipients="
                + recipients.size() + "]";
    }
}
