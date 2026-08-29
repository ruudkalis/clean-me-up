package com.effcode.clean.me.rest.email.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EmailTest {

    @Test
    @DisplayName("keeps the values it was built with")
    void exposesValues() {
        Email email = Email.builder()
                .recipients(Arrays.asList("a@example.com", "b@example.com"))
                .subject("Subject")
                .content("Content")
                .build();

        assertThat(email.getRecipients()).containsExactly("a@example.com", "b@example.com");
        assertThat(email.getSubject()).isEqualTo("Subject");
        assertThat(email.getContent()).isEqualTo("Content");
    }

    @Test
    @DisplayName("collects recipients added one by one")
    void collectsSingleRecipients() {
        Email email = Email.builder()
                .recipient("a@example.com")
                .recipient("b@example.com")
                .subject("Subject")
                .content("Content")
                .build();

        assertThat(email.getRecipients()).containsExactly("a@example.com", "b@example.com");
    }

    @Test
    @DisplayName("copies the recipient list so later mutation cannot leak in")
    void defensivelyCopiesRecipients() {
        List<String> mutable = new ArrayList<>(Collections.singletonList("a@example.com"));
        Email email = Email.builder().recipients(mutable).subject("Subject").content("Content").build();

        mutable.add("intruder@example.com");

        assertThat(email.getRecipients()).containsExactly("a@example.com");
    }

    @Test
    @DisplayName("exposes an unmodifiable recipient list")
    void recipientsAreUnmodifiable() {
        Email email = email();

        assertThatThrownBy(() -> email.getRecipients().add("intruder@example.com"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    @DisplayName("a builder can be reused to derive a second email")
    void builderIsReusable() {
        Email.Builder builder = Email.builder().recipient("a@example.com").subject("Subject");

        Email first = builder.content("First").build();
        Email second = builder.content("Second").build();

        assertThat(first.getContent()).isEqualTo("First");
        assertThat(second.getContent()).isEqualTo("Second");
        assertThat(first.getRecipients()).isEqualTo(second.getRecipients());
    }

    @Test
    @DisplayName("rejects a null recipient")
    void rejectsNullRecipients() {
        assertThatThrownBy(() -> Email.builder().recipients(null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> Email.builder().recipient(null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("rejects building without a recipient")
    void rejectsEmptyRecipients() {
        assertThatThrownBy(() -> Email.builder().subject("Subject").content("Content").build())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("recipients");
    }

    @Test
    @DisplayName("rejects building without a subject or content")
    void rejectsMissingFields() {
        assertThatThrownBy(() -> Email.builder().recipient("a@example.com").content("Content").build())
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("subject");
        assertThatThrownBy(() -> Email.builder().recipient("a@example.com").subject("Subject").build())
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("content");
    }

    @Test
    @DisplayName("never puts recipients or content into toString")
    void toStringHidesPersonalData() {
        Email email = Email.builder()
                .recipient("someone@example.com")
                .subject("Subject")
                .content("Very secret content")
                .build();

        assertThat(email.toString())
                .doesNotContain("someone@example.com")
                .doesNotContain("Very secret content")
                .contains("recipients=1")
                .contains("contentLength=19");
    }

    @Test
    @DisplayName("is compared by value")
    void equalsAndHashCode() {
        Email first = email();
        Email second = email();
        Email other = Email.builder().recipient("a@example.com").subject("Other").content("Content").build();

        assertThat(first).isEqualTo(second).hasSameHashCodeAs(second);
        assertThat(first).isNotEqualTo(other);
    }

    private static Email email() {
        return Email.builder().recipient("a@example.com").subject("Subject").content("Content").build();
    }
}
