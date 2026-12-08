package com.aivle.bookapp.exception;

import org.springframework.http.HttpStatus;

public class InsightsException extends RuntimeException {
    private final HttpStatus status;
    public InsightsException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }
    public HttpStatus status() { return status; }
}
