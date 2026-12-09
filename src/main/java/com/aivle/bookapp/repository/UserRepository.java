package com.aivle.bookapp.repository;

import com.aivle.bookapp.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserRepository extends JpaRepository<User, String> {
    List<User> findByIdAndPassword(String userId, String password);

    // 한서진: 회원가입·정보 수정 시 이메일 중복 확인
    boolean existsByEmail(String email);
}