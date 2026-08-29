package com.effcode.clean.me.rest.common.error;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Uniform error body returned for every failed request.
 *
 * <p>Built through {@link #builder()}: the body has several optional parts
 * (field violations above all) and a builder keeps the error-handling code free
 * from long, positional constructor calls.
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public final class ApiError {

    private final OffsetDateTime timestamp;
    private final int status;
    private final String error;
    private final String message;
    private final String path;
    private final List<FieldViolation> violations;

    private ApiError(Builder builder) {
        this.timestamp = builder.timestamp;
        this.status = builder.status;
        this.error = builder.error;
        this.message = builder.message;
        this.path = builder.path;
        this.violations = Collections.unmodifiableList(new ArrayList<>(builder.violations));
    }

    public static Builder builder() {
        return new Builder();
    }

    public OffsetDateTime getTimestamp() {
        return timestamp;
    }

    public int getStatus() {
        return status;
    }

    public String getError() {
        return error;
    }

    public String getMessage() {
        return message;
    }

    public String getPath() {
        return path;
    }

    public List<FieldViolation> getViolations() {
        return violations;
    }

    /** Fluent builder for {@link ApiError}. */
    public static final class Builder {

        private final List<FieldViolation> violations = new ArrayList<>();
        private OffsetDateTime timestamp;
        private int status;
        private String error;
        private String message;
        private String path;

        private Builder() {
            // use ApiError.builder()
        }

        public Builder timestamp(OffsetDateTime timestamp) {
            this.timestamp = timestamp;
            return this;
        }

        public Builder status(int status) {
            this.status = status;
            return this;
        }

        public Builder error(String error) {
            this.error = error;
            return this;
        }

        public Builder message(String message) {
            this.message = message;
            return this;
        }

        public Builder path(String path) {
            this.path = path;
            return this;
        }

        public Builder violation(String field, String message) {
            this.violations.add(new FieldViolation(field, message));
            return this;
        }

        public Builder violations(Collection<FieldViolation> violations) {
            if (violations != null) {
                this.violations.addAll(violations);
            }
            return this;
        }

        public ApiError build() {
            return new ApiError(this);
        }
    }

    /** A single rejected field, so clients can highlight the offending input. */
    public static final class FieldViolation {

        private final String field;
        private final String message;

        public FieldViolation(String field, String message) {
            this.field = field;
            this.message = message;
        }

        public String getField() {
            return field;
        }

        public String getMessage() {
            return message;
        }
    }
}
