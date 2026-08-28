package com.effcode.clean.me.rest.email.submission;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.effcode.clean.me.rest.email.domain.Email;

class EmailFingerprintTest {

    @Test
    @DisplayName("is stable for the same payload")
    void isStable() {
        assertThat(EmailFingerprint.of(email("Subject", "Content")))
                .isEqualTo(EmailFingerprint.of(email("Subject", "Content")));
    }

    @Test
    @DisplayName("changes when any part of the payload changes")
    void differsPerPayload() {
        String base = EmailFingerprint.of(email("Subject", "Content"));

        assertThat(EmailFingerprint.of(email("Other", "Content"))).isNotEqualTo(base);
        assertThat(EmailFingerprint.of(email("Subject", "Other"))).isNotEqualTo(base);
        assertThat(EmailFingerprint.of(Email.builder()
                .recipients(Arrays.asList("a@example.com", "b@example.com"))
                .subject("Subject")
                .content("Content")
                .build())).isNotEqualTo(base);
    }

    @Test
    @DisplayName("does not confuse two recipients with one joined address")
    void separatesRecipients() {
        String two = EmailFingerprint.of(Email.builder()
                .recipients(Arrays.asList("a@example.com", "b@example.com"))
                .subject("Subject")
                .content("Content")
                .build());
        String joined = EmailFingerprint.of(Email.builder()
                .recipient("a@example.com b@example.com")
                .subject("Subject")
                .content("Content")
                .build());

        assertThat(two).isNotEqualTo(joined);
    }

    private static Email email(String subject, String content) {
        return Email.builder().recipient("a@example.com").subject(subject).content(content).build();
    }
}
