package com.aivle.bookapp.exception;

public class MemberNotFoundException extends RuntimeException{

    public MemberNotFoundException(Long id) {
        super("Member not found: " + id);
    }

    public MemberNotFoundException(String email) {
        super("Member not found:" + email);
    }
}
