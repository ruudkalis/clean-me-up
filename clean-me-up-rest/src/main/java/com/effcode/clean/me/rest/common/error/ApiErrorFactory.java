package com.effcode.clean.me.rest.common.error;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;

import com.effcode.clean.me.rest.common.error.ApiError.FieldViolation;

/**
 * Builds the one error body the API speaks, so that every advice - generic or
 * feature specific - answers in exactly the same shape.
 */
@Component
public class ApiErrorFactory {

    private final Clock clock;

    public ApiErrorFactory(Clock clock) {
        this.clock = clock;
    }

    public ResponseEntity<Object> respond(HttpStatus status, String message, WebRequest request) {
        return respond(status, message, request, null, new HttpHeaders());
    }

    public ResponseEntity<Object> respond(HttpStatus status, String message, WebRequest request,
            List<FieldViolation> violations, HttpHeaders headers) {
        ApiError body = ApiError.builder()
                .timestamp(OffsetDateTime.now(clock))
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(message)
                .path(pathOf(request))
                .violations(violations)
                .build();
        return new ResponseEntity<Object>(body, headers, status);
    }

    public String pathOf(WebRequest request) {
        if (request instanceof ServletWebRequest) {
            return ((ServletWebRequest) request).getRequest().getRequestURI();
        }
        return request.getDescription(false);
    }
}
