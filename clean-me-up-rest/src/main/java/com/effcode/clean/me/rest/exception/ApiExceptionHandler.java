package com.effcode.clean.me.rest.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(InvalidEmailRequestException.class)
    ResponseEntity<Void> handleInvalidEmailRequest(InvalidEmailRequestException exception) {
        log.warn("Email request rejected: {}", exception.getMessage());
        return ResponseEntity.badRequest().build();
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<Void> handleUnreadableRequest(HttpMessageNotReadableException exception) {
        log.warn("Email request rejected because its body is missing or malformed", exception);
        return ResponseEntity.badRequest().build();
    }

    @ExceptionHandler(EmailQueueFullException.class)
    ResponseEntity<Void> handleQueueFull(EmailQueueFullException exception) {
        log.warn("Email request rejected because processing capacity is exhausted", exception);
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).build();
    }
}
