package com.effcode.clean.me.rest.email.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;

import java.util.Arrays;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.effcode.clean.me.rest.email.domain.Email;
import com.effcode.clean.me.rest.email.domain.EmailDeliveryException;
import com.effcode.clean.me.support.SmtpEmail;
import com.effcode.clean.me.support.SmtpHandler;

@ExtendWith(MockitoExtension.class)
class SmtpEmailSenderTest {

    private static final int MAX_CONTENT_LENGTH = 65000;

    @Mock
    private SmtpHandler smtpHandler;

    private SmtpEmailSender smtpEmailSender;

    @BeforeEach
    void setUp() {
        SmtpProperties smtpProperties = new SmtpProperties();
        smtpProperties.setMaxContentLength(MAX_CONTENT_LENGTH);
        smtpProperties.setUsername("configured-user");
        smtpProperties.setPassword("configured-secret");

        smtpEmailSender = new SmtpEmailSender(smtpHandler, smtpProperties);
    }

    @Test
    void mapsEmailFieldsOntoSmtpEmail() {
        smtpEmailSender.send(new Email(Arrays.asList("a@example.com", "b@example.com"), "Subject", "Body"));

        ArgumentCaptor<SmtpEmail> captor = ArgumentCaptor.forClass(SmtpEmail.class);
        verify(smtpHandler).post(captor.capture());
        SmtpEmail delivered = captor.getValue();
        assertThat(delivered.adrs).containsExactly("a@example.com", "b@example.com");
        assertThat(delivered.subject).isEqualTo("Subject");
        assertThat(delivered.content).isEqualTo("Body");
        assertThat(delivered.username).isEqualTo("configured-user");
        assertThat(delivered.password).isEqualTo("configured-secret");

    }

    @Test
    void throwsWhenContentExceedsMaxLength() {
        Email email = new Email(Arrays.asList("a@example.com"), "Subject", characters(MAX_CONTENT_LENGTH + 1));

        assertThatThrownBy(() -> smtpEmailSender.send(email))
                .isInstanceOf(EmailDeliveryException.class);
    }

    private static String characters(int length) {
        char[] chars = new char[length];
        Arrays.fill(chars, 'a');
        return new String(chars);
    }
}
