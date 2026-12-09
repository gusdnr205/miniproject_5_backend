package com.aivle.bookapp.service;

import com.aivle.bookapp.config.PasswordHasher;
import com.aivle.bookapp.domain.User;
import com.aivle.bookapp.exception.InvalidResetCodeException;
import com.aivle.bookapp.exception.TooManyRequestsException;
import com.aivle.bookapp.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

// 비밀번호 재설정: 이메일로 6자리 코드 발송 → 코드 확인 후 새 비밀번호 저장
@Service
@RequiredArgsConstructor
public class PasswordResetService {

    private static final Duration CODE_TTL = Duration.ofMinutes(10);        // 코드 유효시간
    private static final Duration RESEND_INTERVAL = Duration.ofSeconds(60); // 재발송 최소 간격
    private static final int MAX_ATTEMPTS = 5;                              // 이만큼 틀리면 코드 폐기

    // 예측할 수 없는 난수 (Random은 다음 값을 추측할 수 있어 보안용으로 쓰면 안 됨)
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final MailService mailService;

    // 1단계: 코드 발송.
    // 아이디가 없거나 이메일이 다르면 아무것도 하지 않고 정상 종료 → 컨트롤러가 항상 같은 메시지를 돌려줌
    // (응답만 보고 "이 아이디가 가입돼 있는지"를 알아낼 수 없게)
    // 메일 발송이 실패하면 예외 → 롤백되어 발송 시각이 저장되지 않으므로 바로 다시 시도할 수 있음
    @Transactional
    public void requestCode(String id, String email) {
        User user = userRepository.findById(id).orElse(null);
        if (user == null || user.getEmail() == null
                || !user.getEmail().equals(normalizeEmail(email))) {
            return;
        }

        Instant now = Instant.now();
        if (user.getResetCodeSentAt() != null
                && now.isBefore(user.getResetCodeSentAt().plus(RESEND_INTERVAL))) {
            throw new TooManyRequestsException("인증코드는 60초에 한 번만 요청할 수 있습니다.");
        }

        String code = "%06d".formatted(RANDOM.nextInt(1_000_000));   // 000000 ~ 999999
        user.setResetCodeHash(passwordHasher.hash(code));            // 코드도 평문 저장 안 함
        user.setResetCodeExpiresAt(now.plus(CODE_TTL));
        user.setResetCodeAttempts(0);
        user.setResetCodeSentAt(now);

        mailService.sendPasswordResetCode(user.getEmail(), code);
    }

    // 2단계: 코드 확인 + 새 비밀번호 저장.
    // noRollbackFor: 코드가 틀려서 예외를 던져도 "틀린 횟수 +1"과 "코드 폐기"는 DB에 남아야 함
    // (기본 설정이면 RuntimeException 발생 시 이 메서드의 변경이 전부 롤백되어 5회 제한이 동작하지 않음)
    @Transactional(noRollbackFor = InvalidResetCodeException.class)
    public void confirm(String id, String code, String newPassword) {
        User user = userRepository.findById(id).orElseThrow(InvalidResetCodeException::new);
        if (user.getResetCodeHash() == null || user.getResetCodeExpiresAt() == null) {
            throw new InvalidResetCodeException();
        }

        if (Instant.now().isAfter(user.getResetCodeExpiresAt())) {
            clearCode(user);
            throw new InvalidResetCodeException();
        }

        if (!passwordHasher.matches(code, user.getResetCodeHash())) {
            int attempts = (user.getResetCodeAttempts() == null ? 0 : user.getResetCodeAttempts()) + 1;
            if (attempts >= MAX_ATTEMPTS) {
                clearCode(user);
            } else {
                user.setResetCodeAttempts(attempts);
            }
            throw new InvalidResetCodeException();
        }

        user.setPassword(passwordHasher.hash(newPassword));
        clearCode(user);   // 한 번 쓴 코드는 재사용 불가
    }

    // 코드 관련 값 비우기. 발송 시각(resetCodeSentAt)은 60초 제한을 위해 남겨 둠
    private void clearCode(User user) {
        user.setResetCodeHash(null);
        user.setResetCodeExpiresAt(null);
        user.setResetCodeAttempts(null);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
