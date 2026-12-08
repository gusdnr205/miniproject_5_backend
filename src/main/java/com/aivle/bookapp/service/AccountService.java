package com.aivle.bookapp.service;

import com.aivle.bookapp.config.ApiKeyCipher;
import com.aivle.bookapp.config.PasswordHasher;
import com.aivle.bookapp.domain.User;
import com.aivle.bookapp.dto.AvailabilityResponse;
import com.aivle.bookapp.dto.SignupRequest;
import com.aivle.bookapp.dto.SignupResponse;
import com.aivle.bookapp.exception.DuplicateUserException;
import com.aivle.bookapp.exception.InvalidFieldException;
import com.aivle.bookapp.repository.GenreRepository;
import com.aivle.bookapp.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

// 회원가입·마이페이지(정보 수정, API Key) 담당 서비스 (팀원 UserService와 분리해 충돌 최소화)
@Service
@RequiredArgsConstructor
public class AccountService {

    private static final Pattern ID_PATTERN = Pattern.compile("^[a-zA-Z0-9_]{4,20}$");

    private final UserRepository userRepository;
    private final GenreRepository genreRepository;
    private final PasswordHasher passwordHasher;
    private final ApiKeyCipher apiKeyCipher;

    // 아이디 중복 확인 (회원가입 화면에서 입력과 동시에 호출)
    @Transactional(readOnly = true)
    public AvailabilityResponse checkIdAvailable(String id) {
        if (id == null || !ID_PATTERN.matcher(id).matches()) {
            throw new InvalidFieldException("id", "아이디는 영문·숫자·_ 4~20자입니다.");
        }
        return new AvailabilityResponse(!userRepository.existsById(id));
    }

    // 회원가입
    @Transactional
    public SignupResponse signup(SignupRequest request) {
        // 1) 아이디 중복 (save()는 같은 ID면 덮어쓰므로 반드시 먼저 확인)
        if (userRepository.existsById(request.id())) {
            throw DuplicateUserException.id();
        }
        // 2) 이메일 중복 (소문자로 통일해서 비교·저장)
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmail(email)) {
            throw DuplicateUserException.email();
        }
        // 3) 장르 검증
        List<Long> genres = validateGenres(request.genres());

        // 4) 저장할 User 만들기 (비밀번호는 해시)
        User user = new User();
        user.setId(request.id());
        user.setUserNm(request.userNm().trim());
        user.setPassword(passwordHasher.hash(request.password()));
        user.setEmail(email);
        user.setPreferredGenres(new ArrayList<>(genres));
        Instant now = Instant.now();
        user.setCreatedAt(now);
        user.setUpdatedAt(now);

        // 5) API Key는 선택: 값이 있을 때만 암호화해서 저장
        if (request.apiKey() != null && !request.apiKey().isBlank()) {
            applyApiKey(user, request.apiKey().trim());
        }

        userRepository.save(user);
        return new SignupResponse(user.getId(), user.getUserNm());
    }

    // 장르: 정확히 3개, 중복 없음, 모두 genres 테이블에 존재 (T9 정보 수정에서도 재사용)
    List<Long> validateGenres(List<Long> genres) {
        if (genres == null || genres.size() != 3 || genres.contains(null)) {
            throw new InvalidFieldException("genres", "주요 장르는 정확히 3개 선택해야 합니다.");
        }
        if (new HashSet<>(genres).size() != 3) {
            throw new InvalidFieldException("genres", "같은 장르를 중복 선택할 수 없습니다.");
        }
        if (genreRepository.findAllById(genres).size() != 3) {
            throw new InvalidFieldException("genres", "존재하지 않는 장르가 포함되어 있습니다.");
        }
        return genres;
    }

    // API Key 암호화 후 User에 담기 (평문은 저장하지 않음, T9 등록·변경에서도 재사용)
    private void applyApiKey(User user, String plainKey) {
        ApiKeyCipher.Encrypted encrypted = apiKeyCipher.encrypt(user.getId(), plainKey);
        user.setApiKeyCiphertext(encrypted.ciphertext());
        user.setApiKeyIv(encrypted.iv());
        user.setApiKeyUpdatedAt(Instant.now());
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}