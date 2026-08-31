package com.effcode.clean.me.rest.api;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.effcode.clean.me.rest.api.dto.EmailRequest;
import com.effcode.clean.me.rest.service.EmailService;

import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
    "resilience4j.ratelimiter.instances.sendEmail.limit-for-period=1",
    "resilience4j.ratelimiter.instances.sendEmail.limit-refresh-period=60s",
    "resilience4j.ratelimiter.instances.sendEmail.timeout-duration=0"
})
class EmailControllerRateLimitTest {

  private static final String ADDRESS = "user@example.com";
  private static final String SUBJECT = "Hello";
  private static final String CONTENT = "Message body";

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private JsonMapper jsonMapper;

  @MockitoBean
  private EmailService emailService;

  @Test
  void sendEmail_whenRateLimitExceeded_returnsTooManyRequests() throws Exception {
    String requestJson = jsonMapper.writeValueAsString(new EmailRequest(ADDRESS, SUBJECT, CONTENT));

    mockMvc.perform(post("/api/v1/emails")
            .contentType(APPLICATION_JSON)
            .content(requestJson))
        .andExpect(status().isCreated());

    mockMvc.perform(post("/api/v1/emails")
            .contentType(APPLICATION_JSON)
            .content(requestJson))
        .andExpect(status().isTooManyRequests())
        .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.title").value("Rate limit exceeded"))
        .andExpect(jsonPath("$.status").value(429))
        .andExpect(jsonPath("$.detail").value("Too many requests. Please try again later."));

    verify(emailService, times(1)).send(eq(ADDRESS), eq(SUBJECT), eq(CONTENT));
    verifyNoMoreInteractions(emailService);
  }

}
