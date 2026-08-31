package com.effcode.clean.me.rest.adapter;

import static org.mockito.Mockito.verify;

import com.effcode.clean.me.support.SmtpEmail;
import com.effcode.clean.me.support.SmtpHandler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;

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

}
