package com.ducvm.backend.exception;

import java.util.Map;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

/** Base exception for expected API errors raised by services. */
public class ApiException extends RuntimeException {
    private final HttpStatusCode statusCode;
    private final Map<String, String> details;

    public ApiException(HttpStatusCode statusCode, String message) {
        this(statusCode, message, Map.of());
    }

    public ApiException(HttpStatusCode statusCode, String message, Map<String, String> details) {
        super(message);
        this.statusCode = Objects.requireNonNull(statusCode, "statusCode");
        if (!statusCode.isError()) {
            throw new IllegalArgumentException("ApiException requires an error HTTP status");
        }
        this.details = details == null ? Map.of() : Map.copyOf(details);
    }

    public ApiException(HttpStatus status, String message) {
        this((HttpStatusCode) status, message);
    }

    public HttpStatusCode getStatusCode() {
        return statusCode;
    }

    public Map<String, String> getDetails() {
        return details;
    }
}
