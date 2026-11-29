package com.klu.microservices.auth.exception;

import org.springframework.http.HttpStatus;

/**
 * Base runtime exception for structured HTTP error responses in auth-service.
 */
public class ApiException extends RuntimeException {
    private final HttpStatus status;
    private final String error;

    public ApiException(HttpStatus status, String error, String message) {
        super(message);
        this.status = status;
        this.error = error;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getError() {
        return error;
    }
}
