package com.effcode.clean.me.rest.common.aop;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;

import com.effcode.clean.me.rest.email.config.SmtpProperties;
import com.effcode.clean.me.rest.email.error.EmailDeliveryException;
import com.effcode.clean.me.rest.email.error.EmailNotFoundException;
import com.effcode.clean.me.rest.email.domain.Email;
import com.effcode.clean.me.rest.email.transport.SmtpEmailSender;
import com.effcode.clean.me.support.SmtpEmail;
import com.effcode.clean.me.support.SmtpHandler;

/**
 * Unit test for the error-handling aspect, applied to a real service instance
 * through an AspectJ proxy - no Spring context needed.
 */
class ServiceExceptionTranslationAspectTest {

    private SmtpHandler smtpHandler;
    private SmtpEmailSender proxiedSender;

    @BeforeEach
    void setUp() {
        smtpHandler = mock(SmtpHandler.class);

        SmtpProperties properties = new SmtpProperties();
        properties.setUsername("user");
        properties.setPassword("password");

        AspectJProxyFactory factory = new AspectJProxyFactory(new SmtpEmailSender(smtpHandler, properties));
        factory.addAspect(new ServiceExceptionTranslationAspect());
        proxiedSender = factory.getProxy();
    }

    @Test
    @DisplayName("does not interfere with a successful call")
    void passesThroughSuccess() {
        assertThatCode(() -> proxiedSender.send(email())).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("translates an unexpected transport failure into EmailDeliveryException")
    void translatesUnexpectedFailure() {
        doThrow(new IllegalStateException("smtp down")).when(smtpHandler).post(any(SmtpEmail.class));

        assertThatThrownBy(() -> proxiedSender.send(email()))
                .isInstanceOf(EmailDeliveryException.class)
                .hasRootCauseInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Mail transport failed");
    }

    @Test
    @DisplayName("re-throws an already translated failure without wrapping it twice")
    void doesNotDoubleWrap() {
        EmailDeliveryException original = new EmailDeliveryException("already translated", new RuntimeException());
        doThrow(original).when(smtpHandler).post(any(SmtpEmail.class));

        assertThatThrownBy(() -> proxiedSender.send(email())).isSameAs(original);
    }

    @Test
    @DisplayName("lets other application exceptions through untouched")
    void doesNotWrapApplicationExceptions() {
        EmailNotFoundException original = new EmailNotFoundException("message-1");
        doThrow(original).when(smtpHandler).post(any(SmtpEmail.class));

        assertThatThrownBy(() -> proxiedSender.send(email())).isSameAs(original);
    }

    @Test
    @DisplayName("lets caller mistakes through untouched so they can be mapped to 4xx")
    void doesNotWrapIllegalArgument() {
        IllegalArgumentException original = new IllegalArgumentException("bad argument");
        doThrow(original).when(smtpHandler).post(any(SmtpEmail.class));

        assertThatThrownBy(() -> proxiedSender.send(email())).isSameAs(original);
    }

    private Email email() {
        return Email.builder().recipient("a@example.com").subject("Subject").content("Content").build();
    }
}
