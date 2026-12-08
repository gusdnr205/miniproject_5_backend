package com.aivle.bookapp.exception;

// '완료' 저장인데 필수값(소개·장르)이 빠졌을 때
public class BookValidationException extends RuntimeException {
    public BookValidationException(String message) { super(message); }
}