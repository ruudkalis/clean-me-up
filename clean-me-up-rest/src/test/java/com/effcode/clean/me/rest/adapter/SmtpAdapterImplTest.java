package com.effcode.clean.me.rest.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.effcode.clean.me.rest.error.EmailDeliveryException;
import com.effcode.clean.me.support.SmtpEmail;
import com.effcode.clean.me.support.SmtpHandler;

@ExtendWith(MockitoExtension.class)
class SmtpAdapterImplTest {

  private static final String ADDRESS = "user@example.com";
  private static final String SUBJECT = "Subject";
  private static final String CONTENT = "Body";

  @Mock
  private SmtpHandler smtpHandler;

  @InjectMocks
  private SmtpAdapterImpl smtpAdapter;

  @Test
  void send_mapsFieldsAndPostsToSmtpHandler() {
    smtpAdapter.send(ADDRESS, SUBJECT, CONTENT);

    ArgumentCaptor<SmtpEmail> captor = ArgumentCaptor.forClass(SmtpEmail.class);
    verify(smtpHandler).post(captor.capture());

    SmtpEmail email = captor.getValue();
    assertThat(email.adrs).containsExactly(ADDRESS);
    assertThat(email.subject).isEqualTo(SUBJECT);
    assertThat(email.content).isEqualTo(CONTENT);
    assertThat(email.username).isEqualTo("foo");
    assertThat(email.password).isEqualTo("secret");
  }

  @Test
  void send_whenSmtpHandlerFails_wrapsInEmailDeliveryException() {
    RuntimeException cause = new RuntimeException("SMTP connection refused");
    doThrow(cause).when(smtpHandler).post(any(SmtpEmail.class));

    assertThatThrownBy(() -> smtpAdapter.send(ADDRESS, SUBJECT, CONTENT))
        .isInstanceOf(EmailDeliveryException.class)
        .hasCause(cause);
  }

}
