package com.aivle.bookapp.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * 없는 ID로 조회·수정·삭제할 때 발생.
 * - 현재는 GlobalExceptionHandler가 먼저 잡아 404 + {"message": ...}로 응답
 * - @ResponseStatus는 Handler가 없을 때를 위한 기본 404 (Handler 방식으로 통일하면 이 줄만 삭제)
 */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class BookNotFoundException extends RuntimeException{

    public BookNotFoundException(Long id) {
        super("Book not found: " + id);
    }
}
