package com.effcode.clean.me.rest.email.api.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.Collections;
import java.util.Set;
import java.util.stream.Collectors;

import javax.validation.ConstraintViolation;
import javax.validation.Validation;
import javax.validation.Validator;
import javax.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Verifies the declarative bean-validation rules of the incoming payload. */
class SendEmailRequestValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    @DisplayName("accepts a well-formed request")
    void acceptsValidRequest() {
        SendEmailRequest request = new SendEmailRequest(
                Collections.singletonList("someone@example.com"), "Subject", "Content");

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    @DisplayName("rejects a missing subject")
    void rejectsMissingSubject() {
        SendEmailRequest request = new SendEmailRequest(
                Collections.singletonList("someone@example.com"), null, "Content");

        assertThat(violatedFields(request)).contains("subject");
    }

    @Test
    @DisplayName("rejects a blank subject")
    void rejectsBlankSubject() {
        SendEmailRequest request = new SendEmailRequest(
                Collections.singletonList("someone@example.com"), "   ", "Content");

        assertThat(violatedFields(request)).contains("subject");
    }

    @Test
    @DisplayName("rejects a missing content")
    void rejectsMissingContent() {
        SendEmailRequest request = new SendEmailRequest(
                Collections.singletonList("someone@example.com"), "Subject", null);

        assertThat(violatedFields(request)).contains("content");
    }

    @Test
    @DisplayName("accepts content exactly at the transport limit")
    void acceptsContentAtLimit() {
        SendEmailRequest request = new SendEmailRequest(Collections.singletonList("someone@example.com"),
                "Subject", repeat('x', SendEmailRequest.MAX_CONTENT_LENGTH));

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    @DisplayName("rejects content above the transport limit")
    void rejectsTooLargeContent() {
        SendEmailRequest request = new SendEmailRequest(Collections.singletonList("someone@example.com"),
                "Subject", repeat('x', SendEmailRequest.MAX_CONTENT_LENGTH + 1));

        assertThat(violatedFields(request)).contains("content");
    }

    @Test
    @DisplayName("rejects an empty recipient list")
    void rejectsEmptyRecipients() {
        SendEmailRequest request = new SendEmailRequest(Collections.<String>emptyList(), "Subject", "Content");

        assertThat(violatedFields(request)).contains("recipients");
    }

    @Test
    @DisplayName("rejects a malformed recipient address")
    void rejectsMalformedRecipient() {
        SendEmailRequest request = new SendEmailRequest(
                Arrays.asList("someone@example.com", "not-an-address"), "Subject", "Content");

        assertThat(violatedFields(request)).anyMatch(field -> field.startsWith("recipients"));
    }

    @Test
    @DisplayName("rejects a subject above the allowed length")
    void rejectsTooLongSubject() {
        SendEmailRequest request = new SendEmailRequest(Collections.singletonList("someone@example.com"),
                repeat('s', SendEmailRequest.MAX_SUBJECT_LENGTH + 1), "Content");

        assertThat(violatedFields(request)).contains("subject");
    }

    private Set<String> violatedFields(SendEmailRequest request) {
        return validator.validate(request).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .collect(Collectors.toSet());
    }

    private static String repeat(char character, int length) {
        char[] chars = new char[length];
        java.util.Arrays.fill(chars, character);
        return new String(chars);
    }
}
