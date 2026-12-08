package com.aivle.bookapp.exception;

public class GenreNotFoundException extends RuntimeException {
    public GenreNotFoundException() {
        super("존재하지 않는 장르입니다. (장르 번호 초과)");
    }
}
