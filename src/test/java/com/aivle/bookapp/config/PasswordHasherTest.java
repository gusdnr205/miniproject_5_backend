package com.aivle.bookapp.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import static org.assertj.core.api.Assertions.assertThat;

// 정서윤: PasswordHasher 단위 테스트 (비밀번호 해시·비교). Spring 없이 진짜 객체로 확인
@TestMethodOrder(MethodOrderer.DisplayName.class)   // 결과를 번호 순으로 표시
class PasswordHasherTest {

    private static final String PASSWORD = "user9876";

    // 테스트 대상: 설정값이 없어서 new로 바로 만듦
    private final PasswordHasher hasher = new PasswordHasher();

    // ===== 1. 정상 동작 =====

    @Test
    @DisplayName("1-1 정상: 해시한 값에 같은 비밀번호를 넣으면 true")
    void matches_samePassword() {
        String stored = hasher.hash(PASSWORD);

        assertThat(hasher.matches(PASSWORD, stored)).isTrue();
    }

    @Test
    @DisplayName("1-2 거부: 다른 비밀번호면 false")
    void matches_wrongPassword() {
        String stored = hasher.hash(PASSWORD);

        assertThat(hasher.matches("user9877", stored)).isFalse();   // 한 글자만 다름
    }

    @Test
    @DisplayName("1-3 형식: 저장 값은 pbkdf2$반복횟수$salt$해시 4칸이고 평문이 보이지 않는다")
    void hash_format() {
        String stored = hasher.hash(PASSWORD);

        assertThat(stored).startsWith("pbkdf2$210000$");
        assertThat(stored.split("\\$")).hasSize(4);
        assertThat(stored).doesNotContain(PASSWORD);
        assertThat(hasher.isHashed(stored)).isTrue();
    }

    @Test
    @DisplayName("1-4 정상: 같은 비밀번호도 해시할 때마다 결과가 다르다 (salt)")
    void hash_differentEachTime() {
        String first = hasher.hash(PASSWORD);
        String second = hasher.hash(PASSWORD);

        // 같으면 DB만 보고 "같은 비밀번호를 쓰는 사람"을 알아챌 수 있음
        assertThat(first).isNotEqualTo(second);
        // 그래도 둘 다 같은 비밀번호로 통과
        assertThat(hasher.matches(PASSWORD, first)).isTrue();
        assertThat(hasher.matches(PASSWORD, second)).isTrue();
    }

    // ===== 2. 비교할 수 없는 값 → false (에러로 죽지 않음) =====

    @Test
    @DisplayName("2-1 거부: 입력 비밀번호가 null이면 false")
    void matches_nullRaw() {
        String stored = hasher.hash(PASSWORD);

        assertThat(hasher.matches(null, stored)).isFalse();
    }

    @Test
    @DisplayName("2-2 거부: 저장 값이 null이면 false, 해시 아님")
    void matches_nullStored() {
        assertThat(hasher.matches(PASSWORD, null)).isFalse();
        assertThat(hasher.isHashed(null)).isFalse();
    }

    @Test
    @DisplayName("2-3 거부: 평문으로 저장된 옛 계정 값은 해시가 아니라서 false")
    void matches_plainStored() {
        // 회원가입 PR 전 DB에는 비밀번호가 평문으로 들어 있음 → UserService가 따로 처리(지연 마이그레이션)
        assertThat(hasher.isHashed(PASSWORD)).isFalse();
        assertThat(hasher.matches(PASSWORD, PASSWORD)).isFalse();
    }

    @Test
    @DisplayName("2-4 거부: pbkdf2로 시작해도 칸 수가 4개가 아니면 false")
    void matches_wrongParts() {
        assertThat(hasher.matches(PASSWORD, "pbkdf2$210000$onlythree")).isFalse();
    }

    @Test
    @DisplayName("2-5 거부: 반복횟수가 숫자가 아니면 false")
    void matches_badIterations() {
        String stored = hasher.hash(PASSWORD);
        String broken = stored.replace("$210000$", "$abc$");

        assertThat(hasher.matches(PASSWORD, broken)).isFalse();
    }

    @Test
    @DisplayName("2-6 거부: salt·해시가 Base64 형식이 아니면 false")
    void matches_badBase64() {
        assertThat(hasher.matches(PASSWORD, "pbkdf2$210000$@@@$@@@")).isFalse();
    }
}
