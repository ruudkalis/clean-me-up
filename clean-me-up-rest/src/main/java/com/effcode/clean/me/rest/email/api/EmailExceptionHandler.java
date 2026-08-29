package com.effcode.clean.me.rest.email.api;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;

import com.effcode.clean.me.rest.common.error.ApiErrorFactory;
import com.effcode.clean.me.rest.email.error.EmailAlreadyDeliveredException;
import com.effcode.clean.me.rest.email.error.EmailDeliveryException;
import com.effcode.clean.me.rest.email.error.EmailNotFoundException;
import com.effcode.clean.me.rest.email.error.IdempotencyConflictException;

/**
 * Maps the failures of the email feature onto HTTP, next to the endpoint that
 * can produce them - the shared advice stays free of feature knowledge.
 *
 * <p>Ordered first so these mappings win over the generic fallback.
 */
@RestControllerAdvice(assignableTypes = EmailController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class EmailExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(EmailExceptionHandler.class);

    private final ApiErrorFactory errors;

    public EmailExceptionHandler(ApiErrorFactory errors) {
        this.errors = errors;
    }

    @ExceptionHandler(EmailNotFoundException.class)
    public ResponseEntity<Object> handleNotFound(EmailNotFoundException exception, WebRequest request) {
        LOG.debug("Unknown message id requested at {}", errors.pathOf(request));
        return errors.respond(HttpStatus.NOT_FOUND, "No such email", request);
    }

    @ExceptionHandler(IdempotencyConflictException.class)
    public ResponseEntity<Object> handleIdempotencyConflict(IdempotencyConflictException exception,
            WebRequest request) {
        LOG.warn("Idempotency key reused for a different email at {}", errors.pathOf(request));
        return errors.respond(HttpStatus.CONFLICT,
                "This Idempotency-Key was already used for a different email", request);
    }

    @ExceptionHandler(EmailAlreadyDeliveredException.class)
    public ResponseEntity<Object> handleAlreadyDelivered(EmailAlreadyDeliveredException exception,
            WebRequest request) {
        LOG.debug("Retry requested for an already delivered email at {}", errors.pathOf(request));
        return errors.respond(HttpStatus.CONFLICT, "This email was already delivered", request);
    }

    @ExceptionHandler(EmailDeliveryException.class)
    public ResponseEntity<Object> handleDeliveryFailure(EmailDeliveryException exception, WebRequest request) {
        LOG.error("Email delivery failed for {}", errors.pathOf(request), exception);
        return errors.respond(HttpStatus.BAD_GATEWAY, "The email could not be delivered", request);
    }
}
