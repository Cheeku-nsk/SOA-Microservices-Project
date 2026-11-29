package com.klu.microservices.book.exception;

import org.springframework.http.HttpStatus;

public class ConflictException extends ApiException {
    public ConflictException(String error, String message) {
        super(HttpStatus.CONFLICT, error, message);
    }
}
