package com.effcode.clean.me.rest.email.submission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.effcode.clean.me.rest.email.domain.Email;
import com.effcode.clean.me.rest.email.error.IdempotencyConflictException;
import com.effcode.clean.me.rest.email.persistence.EmailMessage;
import com.effcode.clean.me.rest.email.persistence.EmailMessageRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EmailSubmissionServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    @Mock
    private EmailMessageRepository repository;

    @Mock
    private MessageIdGenerator messageIdGenerator;

    private EmailSubmissionService service;

    @BeforeEach
    void setUp() {
        service = new EmailSubmissionService(repository, messageIdGenerator, Clock.fixed(NOW, ZoneOffset.UTC));
        when(messageIdGenerator.nextId()).thenReturn("message-1");
        when(repository.saveAndFlush(any(EmailMessage.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    @DisplayName("stores a new message when no idempotency key is given")
    void storesWithoutKey() {
        SubmissionResult result = service.submit(email("Hello"), null);

        assertThat(result.isDuplicate()).isFalse();
        assertThat(result.getMessage().getId()).isEqualTo("message-1");
        assertThat(result.getMessage().getIdempotencyKey()).isNull();
        verify(repository, never()).findByIdempotencyKey(any());
    }

    @Test
    @DisplayName("stores the key and a fingerprint of the payload")
    void storesKeyAndFingerprint() {
        when(repository.findByIdempotencyKey("key-1")).thenReturn(Optional.empty());

        SubmissionResult result = service.submit(email("Hello"), "key-1");

        assertThat(result.isDuplicate()).isFalse();
        assertThat(result.getMessage().getIdempotencyKey()).isEqualTo("key-1");
        assertThat(result.getMessage().getRequestFingerprint())
                .isEqualTo(EmailFingerprint.of(email("Hello")));
    }

    @Test
    @DisplayName("returns the original message when the same key comes back")
    void recognisesRepeatSubmission() {
        EmailMessage first = EmailMessage.pending("message-1", email("Hello"), NOW, "key-1",
                EmailFingerprint.of(email("Hello")));
        when(repository.findByIdempotencyKey("key-1")).thenReturn(Optional.of(first));

        SubmissionResult result = service.submit(email("Hello"), "key-1");

        assertThat(result.isDuplicate()).isTrue();
        assertThat(result.getMessage()).isSameAs(first);
        verify(repository, never()).saveAndFlush(any(EmailMessage.class));
    }

    @Test
    @DisplayName("rejects a key that is reused for a different email")
    void rejectsKeyReuseForDifferentPayload() {
        EmailMessage first = EmailMessage.pending("message-1", email("Hello"), NOW, "key-1",
                EmailFingerprint.of(email("Hello")));
        when(repository.findByIdempotencyKey("key-1")).thenReturn(Optional.of(first));

        assertThatThrownBy(() -> service.submit(email("Something else"), "key-1"))
                .isInstanceOf(IdempotencyConflictException.class)
                .hasMessageContaining("key-1");
    }

    @Test
    @DisplayName("treats a blank key as no key at all")
    void ignoresBlankKey() {
        SubmissionResult result = service.submit(email("Hello"), "   ");

        assertThat(result.getMessage().getIdempotencyKey()).isNull();
        verify(repository, never()).findByIdempotencyKey(any());
    }

    @Test
    @DisplayName("rejects a key that does not fit the column")
    void rejectsOverlongKey() {
        char[] tooLong = new char[EmailSubmissionService.MAX_IDEMPOTENCY_KEY_LENGTH + 1];
        java.util.Arrays.fill(tooLong, 'k');

        assertThatThrownBy(() -> service.submit(email("Hello"), new String(tooLong)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("resolves a lost race by reading the winning message back")
    void findsRaceWinner() {
        EmailMessage winner = EmailMessage.pending("message-2", email("Hello"), NOW, "key-1",
                EmailFingerprint.of(email("Hello")));
        when(repository.findByIdempotencyKey("key-1")).thenReturn(Optional.of(winner));

        SubmissionResult result = service.findByIdempotencyKey(email("Hello"), "key-1");

        assertThat(result.isDuplicate()).isTrue();
        assertThat(result.getMessage().getId()).isEqualTo("message-2");
    }

    private static Email email(String content) {
        return Email.builder().recipient("a@example.com").subject("Subject").content(content).build();
    }
}
