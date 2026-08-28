package com.effcode.clean.me.rest.common.error;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.effcode.clean.me.rest.common.error.ApiError.FieldViolation;

/**
 * Advice-based (AOP) fallback error handling for every controller.
 *
 * <p>It covers what any endpoint can run into - failed validation, an
 * unreadable body, an unsupported method - and, as a last resort, anything
 * unforeseen. Feature specific failures are mapped closer to their feature; see
 * {@code EmailExceptionHandler}. Together with
 * {@link com.effcode.clean.me.rest.common.aop.ServiceExceptionTranslationAspect}
 * this keeps controllers and services free of error-handling noise, and it
 * makes sure internal details are logged but never leaked to the caller.
 *
 * <p>Ordered last so that the more specific advices win.
 */
@RestControllerAdvice
@Order(Ordered.LOWEST_PRECEDENCE)
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final ApiErrorFactory errors;

    public GlobalExceptionHandler(ApiErrorFactory errors) {
        this.errors = errors;
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception,
            HttpHeaders headers, HttpStatus status, WebRequest request) {
        List<FieldViolation> violations = new ArrayList<>();
        for (ObjectError error : exception.getBindingResult().getAllErrors()) {
            String field = error instanceof FieldError ? ((FieldError) error).getField() : error.getObjectName();
            violations.add(new FieldViolation(field, error.getDefaultMessage()));
        }
        LOG.debug("Rejected request to {}: {} violation(s)", errors.pathOf(request), violations.size());
        return errors.respond(status, "Request validation failed", request, violations, headers);
    }

    /** Every exception Spring MVC raises itself passes through here. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception exception, Object body, HttpHeaders headers,
            HttpStatus status, WebRequest request) {
        if (status.is5xxServerError()) {
            LOG.error("Request to {} failed with {}", errors.pathOf(request), status, exception);
        } else {
            LOG.debug("Request to {} rejected with {}: {}", errors.pathOf(request), status, exception.getMessage());
        }
        return errors.respond(status, messageFor(status), request, null, headers);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Object> handleIllegalArgument(IllegalArgumentException exception, WebRequest request) {
        LOG.debug("Invalid argument for {}: {}", errors.pathOf(request), exception.getMessage());
        return errors.respond(HttpStatus.BAD_REQUEST, "Request validation failed", request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpected(Exception exception, WebRequest request) {
        LOG.error("Unhandled error for {}", errors.pathOf(request), exception);
        return errors.respond(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected internal error", request);
    }

    private String messageFor(HttpStatus status) {
        switch (status) {
            case BAD_REQUEST:
                return "Malformed request body";
            case NOT_FOUND:
                return "No such resource";
            case METHOD_NOT_ALLOWED:
                return "Method not allowed for this resource";
            case UNSUPPORTED_MEDIA_TYPE:
                return "Unsupported media type";
            default:
                return status.is5xxServerError() ? "Unexpected internal error" : status.getReasonPhrase();
        }
    }
}
