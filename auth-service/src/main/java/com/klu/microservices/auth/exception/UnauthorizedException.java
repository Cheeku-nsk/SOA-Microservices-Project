package com.klu.microservices.auth.exception;

import org.springframework.http.HttpStatus;

public class UnauthorizedException extends ApiException {
    public UnauthorizedException(String error, String message) {
        super(HttpStatus.UNAUTHORIZED, error, message);
    }
}
