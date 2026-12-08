package com.aivle.bookapp.config;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import static org.assertj.core.api.Assertions.assertThat;

// 정서윤: JwtProvider 단위 테스트 (토큰 발급·검증). Mock 없이 진짜 객체로 확인
@TestMethodOrder(MethodOrderer.DisplayName.class)   // 결과를 번호 순으로 표시
class JwtProviderTest {

    // 테스트용 비밀키 (32글자 이상이어야 함) - 실제 서버 키와 무관
    private static final String SECRET = "test-secret-key-for-unit-test-1234567890";
    private static final String OTHER_SECRET = "another-secret-key-for-unit-test-0987654321";   // 다른 서버의 키라고 가정
    private static final long ONE_HOUR = 3600000L;   // 만료 시간 1시간 (ms)

    // 테스트 대상: Spring 없이 생성자로 직접 만듦
    private final JwtProvider jwtProvider = new JwtProvider(SECRET, ONE_HOUR);

    @Test
    @DisplayName("1 정상: 만든 토큰을 읽으면 ID와 role이 그대로 나온다")
    void createAndParse() {
        // Given: user, ADMIN으로 토큰 발급
        String token = jwtProvider.createToken("user", "ADMIN");

        // When: 같은 키로 다시 읽기
        Claims claims = jwtProvider.parseClaims(token);

        // Then: 넣은 값이 그대로 들어 있는지
        assertThat(claims).isNotNull();
        assertThat(claims.getSubject()).isEqualTo("user");                  // ID는 subject에 저장됨
        assertThat(claims.get("role", String.class)).isEqualTo("ADMIN");    // role은 직접 넣은 claim
    }

    @Test
    @DisplayName("2 위조: 내용(role)을 바꿔치기한 토큰은 거부(null)")
    void tamperedToken() {
        // Given: JWT = 헤더.내용.서명 → USER 토큰의 서명에 ADMIN 토큰의 내용을 끼워 넣음
        String[] userToken = jwtProvider.createToken("user", "USER").split("\\.");
        String[] adminToken = jwtProvider.createToken("user", "ADMIN").split("\\.");
        String forged = userToken[0] + "." + adminToken[1] + "." + userToken[2];

        // When
        Claims claims = jwtProvider.parseClaims(forged);

        // Then: 서명이 내용과 안 맞으므로 통과 못 함
        assertThat(claims).isNull();
    }

    @Test
    @DisplayName("3 다른 키: 다른 비밀키로 만든 토큰은 거부(null)")
    void tokenFromOtherKey() {
        // Given: 다른 키를 가진 JwtProvider가 만든 토큰
        JwtProvider otherProvider = new JwtProvider(OTHER_SECRET, ONE_HOUR);
        String token = otherProvider.createToken("user", "ADMIN");

        // When: 우리 서버 키로 읽기
        Claims claims = jwtProvider.parseClaims(token);

        // Then
        assertThat(claims).isNull();
    }

    @Test
    @DisplayName("4 만료: 유효기간이 지난 토큰은 거부(null)")
    void expiredToken() {
        // Given: 만료 시간을 음수로 → 만들자마자 이미 만료된 토큰
        JwtProvider expiredProvider = new JwtProvider(SECRET, -1000L);
        String token = expiredProvider.createToken("user", "USER");

        // When: 같은 키로 읽어도
        Claims claims = jwtProvider.parseClaims(token);

        // Then: 기간이 지났으므로 통과 못 함
        assertThat(claims).isNull();
    }

    @Test
    @DisplayName("5 형식 오류: 토큰이 아닌 문자열·null은 거부(null)")
    void invalidFormat() {
        // When·Then: 예외가 밖으로 터지지 않고 null로 처리되는지 (서버 500 방지)
        assertThat(jwtProvider.parseClaims("abc")).isNull();
        assertThat(jwtProvider.parseClaims("")).isNull();
        assertThat(jwtProvider.parseClaims(null)).isNull();
    }

    @Test
    @DisplayName("6 role 없음: role 없이 만든 토큰은 role이 비어 있다 (ADMIN으로 취급되지 않음)")
    void tokenWithoutRole() {
        // Given
        String token = jwtProvider.createToken("user", null);

        // When
        Claims claims = jwtProvider.parseClaims(token);

        // Then: 토큰은 유효하지만 role은 없음 → BookService의 "ADMIN".equals(role)은 false
        assertThat(claims).isNotNull();
        assertThat(claims.getSubject()).isEqualTo("user");
        assertThat(claims.get("role", String.class)).isNull();
    }
}
