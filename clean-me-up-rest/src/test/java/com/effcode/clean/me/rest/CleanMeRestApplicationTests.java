package com.effcode.clean.me.rest;

import com.effcode.clean.me.rest.config.SecurityConfig;
import com.effcode.clean.me.rest.controller.EmailController;
import com.effcode.clean.me.rest.dto.EmailRequest;
import com.effcode.clean.me.rest.service.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = EmailController.class)
@Import(SecurityConfig.class)
@TestPropertySource(locations = "classpath:application-test.properties") // REPLACEMENT HERE
class CleanMeRestApplicationTests {

    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private EmailService emailService;

    // FIX: Force MockMvc to explicitly apply your custom SecurityConfig filter chains
    // FIX: Use webAppContextSetup instead of webApplicationContextSetup
    @BeforeEach
    void setUp(WebApplicationContext webApplicationContext) {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(springSecurity())
                .build();
    }


    // --- SECURITY TESTS ---

    @Test
    void shouldReturnUnauthorizedWhenNoCredentialsProvided() throws Exception {
        EmailRequest validSchemaRequest = new EmailRequest("test@test.com", "Subject", "Body Content");

        mockMvc.perform(post("/api/v1/email/send")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validSchemaRequest))
                        .with(csrf()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturnForbiddenWhenCsrfTokenIsMissing() throws Exception {
        EmailRequest request = new EmailRequest("test@example.com", "Subject", "Body");

        mockMvc.perform(post("/api/v1/email/send")
                        .with(httpBasic("api_admin", "SecurePass123!"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    // --- CONTROLLER & VALIDATION TESTS ---

    @Test
    void shouldSendEmailSuccessfullyWithValidData() throws Exception {
        EmailRequest validRequest = new EmailRequest("user@example.com", "Hello", "Welcome to the secure app!");

        doNothing().when(emailService).sendSimpleEmail(any(EmailRequest.class));

        mockMvc.perform(post("/api/v1/email/send")
                        .with(httpBasic("api_admin", "SecurePass123!"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Email sent successfully to user@example.com"));
    }

    @Test
    void shouldReturnBadRequestWhenEmailIsInvalid() throws Exception {
        EmailRequest invalidRequest = new EmailRequest("not-an-email", "Subject", "");

        mockMvc.perform(post("/api/v1/email/send")
                        .with(httpBasic("api_admin", "SecurePass123!"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Validation Failed"))
                .andExpect(jsonPath("$.data.to").value("Invalid email format"))
                .andExpect(jsonPath("$.data.body").value("Email body text is required"));
    }

    @Test
    void shouldReturnBadRequestWhenEmailBodyExceedsSizeLimit() throws Exception {
        String oversizedBody = "A".repeat(6001);
        EmailRequest invalidRequest = new EmailRequest("user@example.com", "Subject", oversizedBody);

        mockMvc.perform(post("/api/v1/email/send")
                        .with(httpBasic("api_admin", "SecurePass123!"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Validation Failed"))
                .andExpect(jsonPath("$.data.body").value("Email body must not exceed 6000 characters"));
    }

    // --- CORS PREFLIGHT TESTS ---

    @Test
    void shouldRejectCorsPreflightFromUntrustedOrigin() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.options("/api/v1/email/send")
                        .header("Origin", "http://malicious-site.com")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldAcceptCorsPreflightFromTrustedOrigin() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.options("/api/v1/email/send")
                        .header("Origin", "http://localhost:3000")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));
    }
}
