package com.aivle.bookapp.exception;

public class ExternalServiceErrorException extends RuntimeException {
    public ExternalServiceErrorException(String serviceName) {
        super("외부 서비스 오류: " + serviceName);
    }
}
