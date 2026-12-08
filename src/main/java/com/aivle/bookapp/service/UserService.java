package com.aivle.bookapp.service;

import com.aivle.bookapp.config.JwtProvider;
import com.aivle.bookapp.config.PasswordHasher;
import com.aivle.bookapp.domain.User;
import com.aivle.bookapp.dto.LoginResponse;
import com.aivle.bookapp.exception.MemberNotFoundException;
import com.aivle.bookapp.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Optional;

// 정서윤 로그인 유지, 이은주 User.id에 조회 이름 정합.
@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    private final JwtProvider jwtProvider;
    private final PasswordHasher passwordHasher; // 비밀번호 해시 비교

    @Transactional
    public List<User> login(String userId, String password) {
        return authenticate(userId, password).map(List::of).orElseGet(List::of);
    }

    @Transactional
    public LoginResponse issueToken(String userId, String password) {
        // 1) 해시 비교. 실패 시 팀 공통 예외 401 + code "MEMBER_NOT_FOUND"
        User user = authenticate(userId, password)
                .orElseThrow(() -> new MemberNotFoundException(0));

        // 2) User에 role 필드가 생기기 전까지 임시로 admin 계정만 ADMIN
        String role = "admin".equals(user.getId()) ? "ADMIN" : "USER";

        // 3) 토큰 만들어서 응답에 담기
        String token = jwtProvider.createToken(user.getId(), role);
        return new LoginResponse(token, user.getId(), user.getUserNm(), role);
    }


    // ID로 찾고 비밀번호 비교. 기존 평문 계정은 로그인 성공 시 해시로 교체(지연 마이그레이션)
    private Optional<User> authenticate(String userId, String rawPassword) {
        if (userId == null || rawPassword == null) {
            return Optional.empty();
        }
        Optional<User> found = userRepository.findById(userId);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        User user = found.get();
        String stored = user.getPassword();

        // 이미 해시된 계정 → 해시 비교
        if (passwordHasher.isHashed(stored)) {
            return passwordHasher.matches(rawPassword, stored) ? Optional.of(user) : Optional.empty();
        }

        // 아직 평문인 계정 → 평문 비교(시간 차이 없는 비교) 후 맞으면 해시로 바꿔 저장
        boolean same = stored != null && MessageDigest.isEqual(
                stored.getBytes(StandardCharsets.UTF_8),
                rawPassword.getBytes(StandardCharsets.UTF_8));
        if (!same) {
            return Optional.empty();
        }
        user.setPassword(passwordHasher.hash(rawPassword));   // 트랜잭션 끝날 때 자동 UPDATE
        return Optional.of(user);
    }
}
