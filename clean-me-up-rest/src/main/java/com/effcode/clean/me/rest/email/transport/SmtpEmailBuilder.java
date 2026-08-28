package com.effcode.clean.me.rest.email.transport;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

import com.effcode.clean.me.support.SmtpEmail;

/**
 * Fluent builder for the legacy {@link SmtpEmail}.
 *
 * <p>The support module is out of bounds for changes, so {@code SmtpEmail}
 * remains a bag of mutable public fields. This builder is the single place that
 * knows how to populate it: callers get a readable, self-validating API and the
 * legacy type never leaks half-initialised instances into the application.
 */
public final class SmtpEmailBuilder {

    private final List<String> recipients = new ArrayList<>();
    private String username;
    private String password;
    private String subject;
    private String content;

    private SmtpEmailBuilder() {
        // use builder()
    }

    public static SmtpEmailBuilder builder() {
        return new SmtpEmailBuilder();
    }

    public SmtpEmailBuilder recipient(String recipient) {
        this.recipients.add(Objects.requireNonNull(recipient, "recipient must not be null"));
        return this;
    }

    public SmtpEmailBuilder recipients(Collection<String> recipients) {
        Objects.requireNonNull(recipients, "recipients must not be null");
        this.recipients.addAll(recipients);
        return this;
    }

    public SmtpEmailBuilder username(String username) {
        this.username = username;
        return this;
    }

    public SmtpEmailBuilder password(String password) {
        this.password = password;
        return this;
    }

    public SmtpEmailBuilder subject(String subject) {
        this.subject = subject;
        return this;
    }

    public SmtpEmailBuilder content(String content) {
        this.content = content;
        return this;
    }

    public SmtpEmail build() {
        if (recipients.isEmpty()) {
            throw new IllegalStateException("At least one recipient is required");
        }
        Objects.requireNonNull(subject, "subject must not be null");
        Objects.requireNonNull(content, "content must not be null");

        SmtpEmail smtpEmail = new SmtpEmail();
        smtpEmail.adrs = recipients.toArray(new String[0]);
        smtpEmail.subject = subject;
        smtpEmail.content = content;
        smtpEmail.username = username;
        smtpEmail.password = password;
        return smtpEmail;
    }
}
