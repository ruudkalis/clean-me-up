package com.effcode.clean.me.rest.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.effcode.clean.me.rest.config.SmtpProperties;
import com.effcode.clean.me.rest.error.EmailDeliveryException;
import com.effcode.clean.me.support.SmtpEmail;
import com.effcode.clean.me.support.SmtpHandler;

@ExtendWith(MockitoExtension.class)
class SmtpAdapterImplTest {

  private static final String ADDRESS = "user@example.com";
  private static final String SUBJECT = "Subject";
  private static final String CONTENT = "Body";

  private static final String SMTP_USERNAME = "test-user";
  private static final String SMTP_PASSWORD = "test-password";

  @Mock
  private SmtpHandler smtpHandler;

  private SmtpAdapterImpl smtpAdapter;

  @BeforeEach
  void setUp() {
    SmtpProperties smtpProperties = new SmtpProperties();
    smtpProperties.setUsername(SMTP_USERNAME);
    smtpProperties.setPassword(SMTP_PASSWORD);
    smtpAdapter = new SmtpAdapterImpl(smtpHandler, smtpProperties);
  }

  @Test
  void sendEmail_whenCalled_mapsFieldsAndPostsToSmtpHandler() {
    smtpAdapter.send(ADDRESS, SUBJECT, CONTENT);

    ArgumentCaptor<SmtpEmail> captor = ArgumentCaptor.forClass(SmtpEmail.class);
    verify(smtpHandler).post(captor.capture());

    SmtpEmail email = captor.getValue();
    assertThat(email.adrs).containsExactly(ADDRESS);
    assertThat(email.subject).isEqualTo(SUBJECT);
    assertThat(email.content).isEqualTo(CONTENT);
    assertThat(email.username).isEqualTo(SMTP_USERNAME);
    assertThat(email.password).isEqualTo(SMTP_PASSWORD);
  }

  @Test
  void sendEmail_whenSmtpHandlerFails_wrapsInEmailDeliveryException() {
    RuntimeException cause = new RuntimeException("SMTP connection refused");
    doThrow(cause).when(smtpHandler).post(any(SmtpEmail.class));

    assertThatThrownBy(() -> smtpAdapter.send(ADDRESS, SUBJECT, CONTENT))
        .isInstanceOf(EmailDeliveryException.class)
        .hasCause(cause);
  }

}
