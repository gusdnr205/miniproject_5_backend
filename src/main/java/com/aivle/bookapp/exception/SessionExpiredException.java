package com.aivle.bookapp.exception;

public class SessionExpiredException extends RuntimeException {
    public SessionExpiredException() {
        super("세션 정보 만료됨. 재로그인 필요");
    }
}
