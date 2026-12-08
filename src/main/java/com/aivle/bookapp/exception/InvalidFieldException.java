package com.aivle.bookapp.exception;

public class InvalidFieldException extends IllegalArgumentException {
    private final String fieldName;

    public InvalidFieldException(String fieldName, String message) {
        super(message);
        this.fieldName = fieldName;
    }

    public String getFieldName() {
        return fieldName;
    }
}
