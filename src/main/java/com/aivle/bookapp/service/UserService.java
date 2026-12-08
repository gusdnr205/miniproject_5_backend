package com.aivle.bookapp.service;

import com.aivle.bookapp.config.JwtProvider;
import com.aivle.bookapp.config.PasswordHasher;
import com.aivle.bookapp.domain.User;
import com.aivle.bookapp.exception.InvalidFieldException;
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
        // main 병합: 빈 ID·비밀번호는 400
        if (userId == null || userId.isBlank()) {
            throw new InvalidFieldException("ID", "아이디를 입력해주세요.");
        }
        if (password == null || password.isBlank()) {
            throw new InvalidFieldException("PASSWORD", "비밀번호를 입력해주세요.");
        }

        /* [원본 – 보존] 평문 비교 (main 병합 시 한서진의 해시 비교로 교체)
        List<User> user = userRepository.findByIdAndPassword(userId, password);
        if (user.isEmpty()) {
            throw new MemberNotFoundException();
        }
        return user;
        */
        // 한서진: 해시 비교 + 기존 평문 계정 지연 마이그레이션. 실패 시 401 (main 동작 유지)
        User user = authenticate(userId, password)
                .orElseThrow(MemberNotFoundException::new);
        return List.of(user);
    }

    @Transactional
    public LoginResponse issueToken(String userId, String password) {
        /* [원본 – 보존] 1) 기존 Repository 메서드로 ID·비밀번호 확인 (평문 비교)
        List<User> users = userRepository.findByIdAndPassword(userId, password);
        if (users.isEmpty()) {
            throw new MemberNotFoundException();
        }
        User user = users.get(0);
        */
        // 1) 한서진: 해시 비교. 실패 시 팀 공통 예외 401 + code "MEMBER_NOT_FOUND"
        User user = authenticate(userId, password)
                .orElseThrow(MemberNotFoundException::new);

        // 2) 권한은 DB(User.role)에 저장된 값을 사용 (값이 없으면 일반 사용자로 취급)
        String role = user.getRole() != null ? user.getRole() : "USER";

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
