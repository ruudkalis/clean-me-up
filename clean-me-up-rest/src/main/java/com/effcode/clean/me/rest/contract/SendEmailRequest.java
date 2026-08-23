package com.effcode.clean.me.rest.contract;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Email content to send")
public record SendEmailRequest(
        @Schema(description = "Recipient email addresses", example = "[\"first@example.com\", \"second@example.com\"]")
        @NotEmpty @Size(max = 100) List<@Email @NotBlank String> receivers,
        @Schema(description = "Email subject", example = "Example subject")
        @NotBlank @Size(max = 255) String subject,
        @Schema(description = "Email body", example = "Example body")
        @NotBlank @Size(max = 65_000) String body) {
}
