package com.effcode.clean.me.rest.email.domain;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Immutable domain representation of an email that is ready to be delivered.
 *
 * <p>The domain model is deliberately kept free from transport (JSON/HTTP) and
 * from the legacy SMTP library types, so that both can evolve independently.
 * Instances are created through {@link #builder()}, which keeps the invariants
 * in one place and the call sites readable.
 */
public final class Email {

    private final List<String> recipients;
    private final String subject;
    private final String content;

    private Email(List<String> recipients, String subject, String content) {
        this.recipients = Collections.unmodifiableList(new ArrayList<>(recipients));
        this.subject = subject;
        this.content = content;
    }

    public static Builder builder() {
        return new Builder();
    }

    public List<String> getRecipients() {
        return recipients;
    }

    public String getSubject() {
        return subject;
    }

    public String getContent() {
        return content;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Email)) {
            return false;
        }
        Email that = (Email) other;
        return recipients.equals(that.recipients)
                && subject.equals(that.subject)
                && content.equals(that.content);
    }

    @Override
    public int hashCode() {
        return Objects.hash(recipients, subject, content);
    }

    /**
     * Intentionally omits the content and the recipients: both may contain
     * personal data that must not end up in the logs.
     */
    @Override
    public String toString() {
        return "Email [recipients=" + recipients.size() + ", subject=" + subject + ", contentLength="
                + content.length() + "]";
    }

    /** Fluent builder that guarantees a fully initialised, valid {@link Email}. */
    public static final class Builder {

        private final List<String> recipients = new ArrayList<>();
        private String subject;
        private String content;

        private Builder() {
            // use Email.builder()
        }

        public Builder recipient(String recipient) {
            this.recipients.add(Objects.requireNonNull(recipient, "recipient must not be null"));
            return this;
        }

        public Builder recipients(Collection<String> recipients) {
            Objects.requireNonNull(recipients, "recipients must not be null");
            this.recipients.addAll(recipients);
            return this;
        }

        public Builder subject(String subject) {
            this.subject = subject;
            return this;
        }

        public Builder content(String content) {
            this.content = content;
            return this;
        }

        public Email build() {
            if (recipients.isEmpty()) {
                throw new IllegalArgumentException("recipients must not be empty");
            }
            return new Email(recipients,
                    Objects.requireNonNull(subject, "subject must not be null"),
                    Objects.requireNonNull(content, "content must not be null"));
        }
    }
}
