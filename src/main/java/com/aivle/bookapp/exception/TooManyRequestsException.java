package com.aivle.bookapp.exception;

public class TooManyRequestsException extends RuntimeException {
    public TooManyRequestsException() { super("로그인 시도가 너무 많습니다."); }
    public TooManyRequestsException(String message) { super(message); }

}
