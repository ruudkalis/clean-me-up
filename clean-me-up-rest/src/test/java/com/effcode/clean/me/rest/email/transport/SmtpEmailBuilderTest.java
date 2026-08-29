package com.effcode.clean.me.rest.email.transport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.effcode.clean.me.support.SmtpEmail;

class SmtpEmailBuilderTest {

    @Test
    @DisplayName("populates every field of the legacy payload")
    void buildsCompletePayload() {
        SmtpEmail email = SmtpEmailBuilder.builder()
                .recipients(Arrays.asList("a@example.com", "b@example.com"))
                .subject("Subject")
                .content("Content")
                .username("user")
                .password("password")
                .build();

        assertThat(email.adrs).containsExactly("a@example.com", "b@example.com");
        assertThat(email.subject).isEqualTo("Subject");
        assertThat(email.content).isEqualTo("Content");
        assertThat(email.username).isEqualTo("user");
        assertThat(email.password).isEqualTo("password");
    }

    @Test
    @DisplayName("accepts recipients added one by one")
    void collectsSingleRecipients() {
        SmtpEmail email = SmtpEmailBuilder.builder()
                .recipient("a@example.com")
                .recipient("b@example.com")
                .subject("Subject")
                .content("Content")
                .build();

        assertThat(email.adrs).containsExactly("a@example.com", "b@example.com");
    }

    @Test
    @DisplayName("refuses to build an email without a recipient")
    void rejectsMissingRecipients() {
        assertThatThrownBy(() -> SmtpEmailBuilder.builder().subject("Subject").content("Content").build())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("recipient");
    }

    @Test
    @DisplayName("refuses to build an email without subject or content")
    void rejectsMissingSubjectOrContent() {
        assertThatThrownBy(() -> SmtpEmailBuilder.builder().recipient("a@example.com").content("Content").build())
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("subject");
        assertThatThrownBy(() -> SmtpEmailBuilder.builder().recipient("a@example.com").subject("Subject").build())
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("content");
    }

    @Test
    @DisplayName("produces an independent instance per build")
    void producesIndependentInstances() {
        SmtpEmailBuilder builder = SmtpEmailBuilder.builder()
                .recipient("a@example.com")
                .subject("Subject")
                .content("Content");

        SmtpEmail first = builder.build();
        SmtpEmail second = builder.build();

        assertThat(first).isNotSameAs(second);
        assertThat(first.adrs).isNotSameAs(second.adrs);
    }
}
