package com.aivle.bookapp.service;

import com.aivle.bookapp.config.ApiKeyCipher;
import com.aivle.bookapp.config.PasswordHasher;
import com.aivle.bookapp.domain.User;
import com.aivle.bookapp.dto.ApiKeyResponse;
import com.aivle.bookapp.dto.AvailabilityResponse;
import com.aivle.bookapp.dto.MyInfoResponse;
import com.aivle.bookapp.dto.MyInfoUpdateRequest;
import com.aivle.bookapp.dto.SignupRequest;
import com.aivle.bookapp.dto.SignupResponse;
import com.aivle.bookapp.exception.DuplicateUserException;
import com.aivle.bookapp.exception.InvalidFieldException;
import com.aivle.bookapp.exception.SessionExpiredException;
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
import java.util.Optional;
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


    // ===== 마이페이지 (loginId는 LoginFilter가 JWT에서 꺼내 준 값 -> 본인 정보만 접근 가능) =====

    // 내 정보 조회
    @Transactional(readOnly = true)
    public MyInfoResponse getMyInfo(String loginId) {
        return toMyInfo(findUser(loginId));
    }

    // 내 정보 수정: null인 필드는 그대로 둠 (PATCH 규칙)
    @Transactional
    public MyInfoResponse updateMyInfo(String loginId, MyInfoUpdateRequest request) {
        User user = findUser(loginId);

        if (request.userNm() != null) {
            String name = request.userNm().trim();
            if (name.isEmpty()) {
                throw new InvalidFieldException("userNm", "이름은 비워 둘 수 없습니다.");
            }
            user.setUserNm(name);
        }

        if (request.email() != null) {
            String email = normalizeEmail(request.email());
            if (email.isEmpty()) {
                throw new InvalidFieldException("email", "이메일은 비워 둘 수 없습니다.");
            }
            // 내 이메일 그대로면 통과, 다른 사람이 쓰는 이메일이면 409
            if (!email.equals(user.getEmail()) && userRepository.existsByEmail(email)) {
                throw DuplicateUserException.email();
            }
            user.setEmail(email);
        }

        if (request.genres() != null) {
            user.setPreferredGenres(new ArrayList<>(validateGenres(request.genres())));
        }

        // 비밀번호 변경: 현재 비밀번호 + 새 비밀번호를 함께 보낸 경우에만
        boolean hasCurrent = request.currentPassword() != null && !request.currentPassword().isBlank();
        boolean hasNew = request.newPassword() != null && !request.newPassword().isBlank();
        if (hasCurrent || hasNew) {
            if (!hasCurrent || !hasNew) {
                throw new InvalidFieldException("currentPassword",
                        "비밀번호를 바꾸려면 현재 비밀번호와 새 비밀번호를 모두 입력하세요.");
            }
            if (!passwordHasher.matches(request.currentPassword(), user.getPassword())) {
                throw new InvalidFieldException("currentPassword", "현재 비밀번호가 일치하지 않습니다.");
            }
            user.setPassword(passwordHasher.hash(request.newPassword()));
        }

        return toMyInfo(user);   // 트랜잭션 끝날 때 변경 내용 자동 UPDATE
    }

    // API Key 등록·변경 (1개만 유지 → 덮어쓰기)
    @Transactional
    public MyInfoResponse saveApiKey(String loginId, String plainKey) {
        User user = findUser(loginId);
        applyApiKey(user, plainKey.trim());
        return toMyInfo(user);
    }

    // API Key 삭제 → 이후 표지 생성 시 직접 입력 방식으로 돌아감
    @Transactional
    public void deleteApiKey(String loginId) {
        User user = findUser(loginId);
        user.setApiKeyCiphertext(null);
        user.setApiKeyIv(null);
        user.setApiKeyUpdatedAt(null);
    }

    // 표지 생성 탭 자동 채우기용 원문 키. 미등록·복호화 실패 시 "" (에러 아님)
    @Transactional(readOnly = true)
    public ApiKeyResponse getDecryptedApiKey(String loginId) {
        User user = findUser(loginId);
        return new ApiKeyResponse(decryptApiKey(user).orElse(""));
    }

    // 토큰은 유효한데 계정이 없으면(삭제 등) 재로그인 필요 → 401
    private User findUser(String loginId) {
        if (loginId == null) {
            throw new SessionExpiredException();
        }
        return userRepository.findById(loginId).orElseThrow(SessionExpiredException::new);
    }

    private Optional<String> decryptApiKey(User user) {
        return apiKeyCipher.decrypt(user.getId(), user.getApiKeyIv(), user.getApiKeyCiphertext());
    }

    // User → 마이페이지 응답 (키 원문 대신 마스킹 값)
    private MyInfoResponse toMyInfo(User user) {
        Optional<String> key = decryptApiKey(user);
        return new MyInfoResponse(
                user.getId(),
                user.getUserNm(),
                user.getEmail(),
                List.copyOf(user.getPreferredGenres()),
                key.isPresent(),
                key.map(this::mask).orElse(""),
                key.isPresent() ? user.getApiKeyUpdatedAt() : null
        );
    }

    // "sk-proj-abcd...wxyz" → "sk-…wxyz" (앞 3자 + 뒤 4자만, 길이는 드러내지 않음)
    private String mask(String key) {
        if (key.length() <= 8) {
            return "****";
        }
        return key.substring(0, 3) + "…" + key.substring(key.length() - 4);
    }
}