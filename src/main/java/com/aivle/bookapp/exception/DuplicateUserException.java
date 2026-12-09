package com.aivle.bookapp.exception;

// 회원 가입 또는 회원 정보 수정 시 아이디 이메일 중복되면 409 error
public class DuplicateUserException extends RuntimeException {

     private final String code;   // DUPLICATE_ID 또는 DUPLICATE_EMAIL

    private DuplicateUserException(String code, String message) {
        super(message);
        this.code = code;
    }

    public static DuplicateUserException id() {
        return new DuplicateUserException("DUPLICATE_ID", "이미 사용 중인 아이디입니다.");
    }

    public static DuplicateUserException email() {
        return new DuplicateUserException("DUPLICATE_EMAIL", "이미 사용 중인 이메일입니다.");
    }

    public String getCode() {
        return code;
    }
    
}
