package com.aivle.bookapp.exception;

// @Valid로 못 잡는 입력 오류(없는 장르, ID 형식, 현재 비밀번호 불일치 등) -> 400 VALIDATION_ERROR
public class InvalidFieldException extends RuntimeException {

    private final String field;

    public InvalidFieldException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
