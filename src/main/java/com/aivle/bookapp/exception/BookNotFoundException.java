package com.aivle.bookapp.exception;

public class BookNotFoundException extends RuntimeException{
    public BookNotFoundException(Long id) {
        super("이 ID의 책을 찾을 수 없습니다.: " + id);
    }
}
