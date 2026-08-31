package com.effcode.clean.me.rest.service.impl;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

import com.effcode.clean.me.rest.adapter.SmtpAdapter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EmailServiceImplTest {

    private static final String ADDRESS = "user@example.com";
    private static final String SUBJECT = "Subject";
    private static final String CONTENT = "Body";

    @Mock
    private SmtpAdapter smtpAdapter;

    @InjectMocks
    private EmailServiceImpl emailService;

    @Test
    void send_delegatesToSmtpAdapter() {
        emailService.send(ADDRESS, SUBJECT, CONTENT);

        verify(smtpAdapter).send(eq(ADDRESS), eq(SUBJECT), eq(CONTENT));
    }

}
