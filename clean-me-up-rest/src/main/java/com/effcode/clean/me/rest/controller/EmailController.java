package com.effcode.clean.me.rest.controller;

import com.effcode.clean.me.rest.dto.ApiResponse;
import com.effcode.clean.me.rest.dto.EmailRequest;
import com.effcode.clean.me.rest.service.EmailService;
import jakarta.validation.Valid;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/email")
public class EmailController {

    private final EmailService emailService;

    public EmailController(EmailService emailService) {
        this.emailService = emailService;
    }

    @PostMapping("/send")
    public ResponseEntity<ApiResponse<String>> sendEmail(@Valid @RequestBody EmailRequest request) {
        emailService.sendSimpleEmail(request);
        return ResponseEntity.ok(ApiResponse.success("Email sent successfully to " + request.to(), null));
    }

    @RequestMapping(value = "/send", method = RequestMethod.OPTIONS)
    public ResponseEntity<Void> getEmailApiScope() {
        return ResponseEntity.ok()
                .allow(HttpMethod.POST, HttpMethod.OPTIONS)
                .header("Access-Control-Allow-Headers", "Authorization, Content-Type, X-XSRF-TOKEN")
                .header("X-API-Max-Body-Characters", "6000")
                .header("X-API-Scope", "email:send")
                .build();
    }
}
