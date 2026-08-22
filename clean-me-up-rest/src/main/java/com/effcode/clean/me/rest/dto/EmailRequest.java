package com.effcode.clean.me.rest.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EmailRequest(
        @NotBlank(message = "Recipient email is required")
        @Email(message = "Invalid email format")
        String to,

        @NotBlank(message = "Subject is required")
        String subject,

        @NotBlank(message = "Email body text is required")
        @Size(max = 6000, message = "Email body must not exceed 6000 characters")
        String body
) {}

