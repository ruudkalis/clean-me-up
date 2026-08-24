package com.effcode.clean.me.rest.email.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import java.util.Collections;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private EmailSender emailSender;

    @InjectMocks
    private EmailService emailService;

    @Test
    void delegatesToEmailSenderWithTheGivenEmail() {
        Email email = new Email(Collections.singletonList("user@example.com"), "Subject", "Body");

        emailService.send(email);

        ArgumentCaptor<Email> captor = ArgumentCaptor.forClass(Email.class);
        verify(emailSender).send(captor.capture());
        assertThat(captor.getValue()).isSameAs(email);
    }

    @Test
    void propagatesEmailDeliveryExceptionWhenSenderThrows() {
        Email email = new Email(Collections.singletonList("user@example.com"), "Subject", "Body");
        doThrow(new EmailDeliveryException("delivery failed")).when(emailSender).send(any(Email.class));

        assertThatThrownBy(() -> emailService.send(email))
                .isInstanceOf(EmailDeliveryException.class);
    }
}
