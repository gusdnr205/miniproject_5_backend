package com.aivle.bookapp.service;

import com.aivle.bookapp.domain.User;
import com.aivle.bookapp.exception.InvalidFieldException;
import com.aivle.bookapp.exception.MemberNotFoundException;
import com.aivle.bookapp.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// 정서윤 로그인 유지, 이은주 User.id에 조회 이름 정합.
@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    @Transactional(readOnly=true)
    public List<User> login(String userId, String password) {
        if (userId == null || userId.isBlank()) {
            throw new InvalidFieldException("ID", "아이디를 입력해주세요.");
        }
        if (password == null || password.isBlank()) {
            throw new InvalidFieldException("PASSWORD", "비밀번호를 입력해주세요.");
        }

        List<User> user = userRepository.findByIdAndPassword(userId, password);

        if (user.isEmpty()) {
            throw new MemberNotFoundException();
        }

        return user;
    }
}
