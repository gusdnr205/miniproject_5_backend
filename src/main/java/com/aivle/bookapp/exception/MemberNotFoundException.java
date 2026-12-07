package com.aivle.bookapp.exception;

public class MemberNotFoundException extends RuntimeException{

    public MemberNotFoundException(Long id) {
        super("아이디를 찾을 수 없습니다.: " + id);    // 디버깅용 id 출력
    }

    public MemberNotFoundException(int pw) {
        super("비밀번호가 일치하지 않습니다.");
    }

    public MemberNotFoundException(String email) {
        super("이 이메일을 가진 사용자가 없습니다.: " + email);    // 디버깅용 email 출력
    }
}
