package com.klu.microservices.auth.exception;

import org.springframework.http.HttpStatus;

public class BadRequestException extends ApiException {
    public BadRequestException(String error, String message) {
        super(HttpStatus.BAD_REQUEST, error, message);
    }
}
