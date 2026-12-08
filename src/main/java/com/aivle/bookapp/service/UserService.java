package com.aivle.bookapp.service;

import com.aivle.bookapp.config.JwtProvider;
import com.aivle.bookapp.domain.User;
import com.aivle.bookapp.exception.InvalidFieldException;
import com.aivle.bookapp.dto.LoginResponse;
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
    private final JwtProvider jwtProvider;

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

    @Transactional(readOnly = true)
    public LoginResponse issueToken(String userId, String password) {
        // 1) 기존 Repository 메서드로 ID·비밀번호 확인
        List<User> users = userRepository.findByIdAndPassword(userId, password);
        if (users.isEmpty()) {
            // 팀 공통 예외: 401 + code "MEMBER_NOT_FOUND"
            throw new MemberNotFoundException();
        }
        User user = users.get(0);

        // 2) 권한은 DB(User.role)에 저장된 값을 사용 (값이 없으면 일반 사용자로 취급)
        String role = user.getRole() != null ? user.getRole() : "USER";

        // 3) 토큰 만들어서 응답에 담기
        String token = jwtProvider.createToken(user.getId(), role);
        return new LoginResponse(token, user.getId(), user.getUserNm(), role);
    }
}
