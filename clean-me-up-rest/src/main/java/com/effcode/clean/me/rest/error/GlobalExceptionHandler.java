package com.effcode.clean.me.rest.error;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import io.github.resilience4j.ratelimiter.RequestNotPermitted;

/**
 * Maps application exceptions to RFC 9457 {@link ProblemDetail} responses.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ProblemDetail> handleValidationErrors(MethodArgumentNotValidException ex) {
    List<ValidationError> errors = ex.getBindingResult().getFieldErrors().stream()
        .map(error -> new ValidationError(error.getField(), error.getDefaultMessage()))
        .toList();

    log.debug("Validation failed: {}", errors);

    ProblemDetail body = ProblemDetail.forStatusAndDetail(
        HttpStatus.BAD_REQUEST,
        "One or more request fields are invalid.");
    body.setTitle("Validation failed");
    body.setProperty("errors", errors);

    return problemResponse(body);
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ProblemDetail> handleMalformedJson(HttpMessageNotReadableException ex) {
    log.debug("Malformed request body");

    ProblemDetail body = ProblemDetail.forStatusAndDetail(
        HttpStatus.BAD_REQUEST,
        "Request body is missing or contains invalid JSON.");
    body.setTitle("Malformed JSON");

    return problemResponse(body);
  }

  @ExceptionHandler(EmailDeliveryException.class)
  public ResponseEntity<ProblemDetail> handleEmailDeliveryFailure(EmailDeliveryException ex) {
    log.error("Email delivery failed", ex);

    ProblemDetail body = ProblemDetail.forStatusAndDetail(
        HttpStatus.BAD_GATEWAY,
        "Email could not be delivered.");
    body.setTitle("Email delivery failed");

    return problemResponse(body);
  }

  @ExceptionHandler(RequestNotPermitted.class)
  public ResponseEntity<ProblemDetail> handleRateLimitExceeded(RequestNotPermitted ex) {
    log.warn("Rate limit exceeded");

    ProblemDetail body = ProblemDetail.forStatusAndDetail(
        HttpStatus.TOO_MANY_REQUESTS,
        "Too many requests. Please try again later.");
    body.setTitle("Rate limit exceeded");

    return problemResponse(body);
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ProblemDetail> handleUnexpectedException(Exception ex) {
    log.error("Unexpected error", ex);

    ProblemDetail body = ProblemDetail.forStatusAndDetail(
        HttpStatus.INTERNAL_SERVER_ERROR,
        "An unexpected error occurred.");
    body.setTitle("Internal server error");

    return problemResponse(body);
  }

  private ResponseEntity<ProblemDetail> problemResponse(ProblemDetail body) {
    return ResponseEntity.status(body.getStatus())
        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .body(body);
  }

  private record ValidationError(String field, String message) {
  }

}
