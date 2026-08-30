package com.effcode.clean.me.rest.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.effcode.clean.me.support.SmtpEmail;
import com.effcode.clean.me.support.SmtpHandler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EmailServiceImplTest {

    @Mock
    private SmtpHandler smtpHandler;

    @InjectMocks
    private EmailServiceImpl emailService;

    private static final String ADDRESS = "user@example.com";
    private static final String SUBJECT = "Subject";
    private static final String CONTENT = "Body";
    private static final int MAX_CONTENT_LENGTH = 65_000;

    @Test
    void send_validRequest_postsEmailAndReturnsTrue() {
        boolean result = emailService.send(ADDRESS, SUBJECT, CONTENT);

        assertThat(result).isTrue();

        ArgumentCaptor<SmtpEmail> captor = ArgumentCaptor.forClass(SmtpEmail.class);
        verify(smtpHandler).post(captor.capture());

        SmtpEmail email = captor.getValue();
        assertThat(email.adrs).containsExactly(ADDRESS);
        assertThat(email.subject).isEqualTo(SUBJECT);
        assertThat(email.content).isEqualTo(CONTENT);
    }

    @Test
    void send_nullSubject_returnsFalseAndDoesNotPost() {
        boolean result = emailService.send(ADDRESS, null, CONTENT);

        assertThat(result).isFalse();
        verify(smtpHandler, never()).post(any());
    }

    @Test
    void send_contentExceedsMaxLength_returnsFalseAndDoesNotPost() {
        String tooLong = "x".repeat(MAX_CONTENT_LENGTH + 1);

        boolean result = emailService.send(ADDRESS, SUBJECT, tooLong);

        assertThat(result).isFalse();
        verify(smtpHandler, never()).post(any());
    }

    @Test
    void send_contentAtMaxLength_postsEmailAndReturnsTrue() {
        String maxLength = "x".repeat(MAX_CONTENT_LENGTH);

        boolean result = emailService.send(ADDRESS, SUBJECT, maxLength);

        assertThat(result).isTrue();
        verify(smtpHandler).post(any(SmtpEmail.class));
    }

    @Test
    void send_nullContent_throwsNullPointerException() {
        assertThatThrownBy(() -> emailService.send(ADDRESS, SUBJECT, null))
                .isInstanceOf(NullPointerException.class);

        verify(smtpHandler, never()).post(any());
    }

}
