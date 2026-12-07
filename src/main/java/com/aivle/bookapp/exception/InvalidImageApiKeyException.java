package com.aivle.bookapp.exception;

public class InvalidImageApiKeyException extends RuntimeException {
    public InvalidImageApiKeyException() {
        super("유효하지 않은 API key입니다.");
    }
}
