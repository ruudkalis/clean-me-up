package com.effcode.clean.me.rest.email.api.dto;

import java.util.List;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.Size;

/** Incoming payload of {@code POST /api/v1/emails}. */
public class SendEmailRequest {

    /** Upper bound accepted by the legacy SMTP transport. */
    public static final int MAX_CONTENT_LENGTH = 65_000;
    public static final int MAX_SUBJECT_LENGTH = 255;
    public static final int MAX_RECIPIENTS = 50;

    @NotEmpty(message = "at least one recipient is required")
    @Size(max = MAX_RECIPIENTS, message = "at most {max} recipients are allowed")
    private List<@NotBlank @Email(message = "must be a well-formed email address") String> recipients;

    @NotBlank(message = "subject is required")
    @Size(max = MAX_SUBJECT_LENGTH, message = "subject must not exceed {max} characters")
    private String subject;

    @NotBlank(message = "content is required")
    @Size(max = MAX_CONTENT_LENGTH, message = "content must not exceed {max} characters")
    private String content;

    public SendEmailRequest() {
        // for Jackson
    }

    public SendEmailRequest(List<String> recipients, String subject, String content) {
        this.recipients = recipients;
        this.subject = subject;
        this.content = content;
    }

    public List<String> getRecipients() {
        return recipients;
    }

    public void setRecipients(List<String> recipients) {
        this.recipients = recipients;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}
