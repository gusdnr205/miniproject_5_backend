package com.aivle.bookapp.service;

import com.aivle.bookapp.config.PasswordHasher;
import com.aivle.bookapp.domain.User;
import com.aivle.bookapp.exception.ExternalServiceErrorException;
import com.aivle.bookapp.exception.InvalidResetCodeException;
import com.aivle.bookapp.exception.TooManyRequestsException;
import com.aivle.bookapp.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

// 비밀번호 재설정 흐름 테스트. 실제 메일 대신 가짜(MailService 목)를 넣고, 보낸 코드를 가로채서 확인
// 클래스에 @Transactional을 붙이지 않음: 붙이면 테스트 전체가 한 트랜잭션이 되어
// "코드가 틀려도 틀린 횟수는 저장된다(noRollbackFor)"를 제대로 검증할 수 없음
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:password-reset-test",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false"})
class PasswordResetServiceTest {

    private static final String PASSWORD = "test-password";

    @Autowired PasswordResetService service;
    @Autowired UserRepository users;
    @Autowired PasswordHasher hasher;
    @MockitoBean MailService mailService;

    // 테스트마다 다른 아이디로 계정 생성 (테스트끼리 영향 없게)
    private User createUser(String id) {
        User user = new User();
        user.setId(id);
        user.setUserNm("테스트");
        user.setPassword(hasher.hash(PASSWORD));
        user.setEmail(id + "@example.com");
        return users.save(user);
    }

    // requestCode 후 메일로 "보낸" 코드를 가로챔
    private String requestAndCaptureCode(User user) {
        service.requestCode(user.getId(), user.getEmail().toUpperCase());   // 대소문자 달라도 일치로 처리
        ArgumentCaptor<String> code = ArgumentCaptor.forClass(String.class);
        verify(mailService).sendPasswordResetCode(eq(user.getEmail()), code.capture());
        return code.getValue();
    }

    private String wrongCode(String code) {
        return code.equals("000000") ? "111111" : "000000";
    }

    @Test
    void unknownIdOrWrongEmailSendsNothingAndThrowsNothing() {
        User user = createUser("reset_unknown");
        service.requestCode("no_such_user", "x@example.com");
        service.requestCode(user.getId(), "other@example.com");
        verify(mailService, never()).sendPasswordResetCode(anyString(), anyString());
    }

    @Test
    void correctCodeChangesPasswordAndCodeCannotBeReused() {
        User user = createUser("reset_ok");
        String code = requestAndCaptureCode(user);
        assertThat(code).matches("\\d{6}");
        // DB에는 코드 원문이 아니라 해시만
        assertThat(users.findById(user.getId()).orElseThrow().getResetCodeHash()).startsWith("pbkdf2$");

        service.confirm(user.getId(), code, "new-password-1");

        User saved = users.findById(user.getId()).orElseThrow();
        assertThat(hasher.matches("new-password-1", saved.getPassword())).isTrue();
        assertThat(saved.getResetCodeHash()).isNull();
        assertThatThrownBy(() -> service.confirm(user.getId(), code, "new-password-2"))
                .isInstanceOf(InvalidResetCodeException.class);
    }

    @Test
    void secondRequestWithin60SecondsIs429() {
        User user = createUser("reset_resend");
        requestAndCaptureCode(user);
        assertThatThrownBy(() -> service.requestCode(user.getId(), user.getEmail()))
                .isInstanceOf(TooManyRequestsException.class);
    }

    @Test
    void wrongAttemptsAreSavedAndFiveWrongDiscardsCode() {
        User user = createUser("reset_attempts");
        String code = requestAndCaptureCode(user);

        assertThatThrownBy(() -> service.confirm(user.getId(), wrongCode(code), "new-password-1"))
                .isInstanceOf(InvalidResetCodeException.class);
        // 예외가 났어도 틀린 횟수는 DB에 저장되어 있어야 함 (noRollbackFor)
        assertThat(users.findById(user.getId()).orElseThrow().getResetCodeAttempts()).isEqualTo(1);

        for (int i = 2; i <= 5; i++) {
            assertThatThrownBy(() -> service.confirm(user.getId(), wrongCode(code), "new-password-1"))
                    .isInstanceOf(InvalidResetCodeException.class);
        }
        // 5회 틀린 뒤에는 맞는 코드도 거부
        assertThatThrownBy(() -> service.confirm(user.getId(), code, "new-password-1"))
                .isInstanceOf(InvalidResetCodeException.class);
        User saved = users.findById(user.getId()).orElseThrow();
        assertThat(saved.getResetCodeHash()).isNull();
        assertThat(hasher.matches(PASSWORD, saved.getPassword())).isTrue();   // 비밀번호는 그대로
    }

    @Test
    void expiredCodeIsRejected() {
        User user = createUser("reset_expired");
        String code = requestAndCaptureCode(user);
        User saved = users.findById(user.getId()).orElseThrow();
        saved.setResetCodeExpiresAt(Instant.now().minusSeconds(1));   // 만료된 것처럼 시간 조작
        users.save(saved);

        assertThatThrownBy(() -> service.confirm(user.getId(), code, "new-password-1"))
                .isInstanceOf(InvalidResetCodeException.class);
        assertThat(users.findById(user.getId()).orElseThrow().getResetCodeHash()).isNull();
    }

    @Test
    void mailFailureRollsBackSoUserCanRetryImmediately() {
        User user = createUser("reset_mailfail");
        doThrow(new ExternalServiceErrorException("메일"))
                .when(mailService).sendPasswordResetCode(anyString(), anyString());

        assertThatThrownBy(() -> service.requestCode(user.getId(), user.getEmail()))
                .isInstanceOf(ExternalServiceErrorException.class);
        // 롤백되어 발송 시각·코드가 저장되지 않음 → 60초 제한에 걸리지 않음
        User saved = users.findById(user.getId()).orElseThrow();
        assertThat(saved.getResetCodeSentAt()).isNull();
        assertThat(saved.getResetCodeHash()).isNull();
    }
}
