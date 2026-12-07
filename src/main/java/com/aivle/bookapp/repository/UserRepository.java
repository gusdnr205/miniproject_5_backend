package com.aivle.bookapp.repository;

import com.aivle.bookapp.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserRepository extends JpaRepository<User, String> {
    // [원본 연결 조정 / 사용자 선택 3A]
    // 이은주 User.id를 유지하므로 정서윤 원본의 userId 조회 이름을 id로 맞춘다.
    List<User> findByIdAndPassword(String userId, String password);
}