package com.aivle.bookapp.service;

import com.aivle.bookapp.domain.User;
import com.aivle.bookapp.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    @Transactional(readOnly=true)
    public List<User> login(String userId, String password) {
        // [원본 연결 조정 / 사용자 선택 3A] 이은주 User.id에 맞춘 Repository 메서드 호출.
        return userRepository.findByIdAndPassword(userId, password);
    }
}
