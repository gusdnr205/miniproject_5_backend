package com.aivle.bookapp.exception;

// 비밀번호 재설정 코드가 틀림/만료/폐기 -> 400 (보안상 어느 이유인지는 알려주지 않음)
public class InvalidResetCodeException extends RuntimeException {
    public InvalidResetCodeException() {
        super("인증코드가 올바르지 않거나 만료되었습니다.");
    }
    
}
