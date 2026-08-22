package com.effcode.clean.me.rest.controller;

import com.effcode.clean.me.rest.config.EmailSecurityProperties;
import com.effcode.clean.me.rest.config.SecurityConfig;
import com.effcode.clean.me.rest.security.EmailRateLimiter;
import com.effcode.clean.me.rest.service.EmailHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EmailController.class)
@Import({SecurityConfig.class, EmailRateLimiter.class})
@EnableConfigurationProperties(EmailSecurityProperties.class)
@TestPropertySource(properties = {
        "email.security.username=test-client",
        "email.security.password=a-test-password-longer-than-16",
        "email.security.requests-per-minute=60",
        "email.security.burst-capacity=20"
})
class EmailControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EmailHandler emailHandler;

    @Test
    void rejectsUnauthenticatedRequests() throws Exception {
        mockMvc.perform(post("/v1/emails")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void acceptsAuthenticatedRequests() throws Exception {
        mockMvc.perform(post("/v1/emails")
                        .with(httpBasic("test-client", "a-test-password-longer-than-16"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest()))
                .andExpect(status().isAccepted());
    }

    private static String validRequest() {
        return """
                {
                  "receivers": ["receiver@example.com"],
                  "subject": "subject",
                  "body": "content"
                }
                """;
    }
}
