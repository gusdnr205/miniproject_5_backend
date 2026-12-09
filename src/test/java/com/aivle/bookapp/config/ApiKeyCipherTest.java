package com.aivle.bookapp.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import java.util.Base64;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// 정서윤: ApiKeyCipher 단위 테스트 (사용자 API Key 암호화·복호화). Spring 없이 진짜 객체로 확인
@TestMethodOrder(MethodOrderer.DisplayName.class)   // 결과를 번호 순으로 표시
class ApiKeyCipherTest {

    // 테스트용 서버 키: 32바이트를 Base64로 (실제 서버 키와 무관)
    private static final String KEY = keyOf(1);
    private static final String OTHER_KEY = keyOf(2);              // 다른 서버(또는 바뀐 키)라고 가정
    private static final String OPENAI_KEY = "sk-test-1234567890abcdef";   // 암호화할 사용자 API Key (가짜)

    // 테스트 대상: 생성자에 키 문자열을 직접 넣어 만듦
    private final ApiKeyCipher cipher = new ApiKeyCipher(KEY);

    // 같은 숫자로 채운 32바이트 키를 Base64 문자열로 만들기
    private static String keyOf(int fill) {
        byte[] raw = new byte[32];
        java.util.Arrays.fill(raw, (byte) fill);
        return Base64.getEncoder().encodeToString(raw);
    }

    // Base64 문자열의 첫 바이트를 바꿔서 다시 Base64로 (위변조 흉내)
    private static String tamper(String base64) {
        byte[] bytes = Base64.getDecoder().decode(base64);
        bytes[0] ^= 1;                                             // 비트 하나만 뒤집기
        return Base64.getEncoder().encodeToString(bytes);
    }

    // ===== 1. 정상 동작 =====

    @Test
    @DisplayName("1-1 정상: 암호화한 값을 같은 사용자로 복호화하면 원래 키가 나온다")
    void encryptAndDecrypt() {
        // Given: user가 API Key를 저장
        ApiKeyCipher.Encrypted enc = cipher.encrypt("user", OPENAI_KEY);

        // When: 같은 user로 꺼내기
        Optional<String> plain = cipher.decrypt("user", enc.iv(), enc.ciphertext());

        // Then
        assertThat(plain).contains(OPENAI_KEY);
    }

    @Test
    @DisplayName("1-2 정상: 같은 키를 두 번 암호화해도 결과가 매번 다르다 (랜덤 IV)")
    void sameInput_differentResult() {
        ApiKeyCipher.Encrypted first = cipher.encrypt("user", OPENAI_KEY);
        ApiKeyCipher.Encrypted second = cipher.encrypt("user", OPENAI_KEY);

        // 결과가 같으면 "같은 키를 쓰는 사용자"를 DB만 보고 알아챌 수 있음
        assertThat(first.iv()).isNotEqualTo(second.iv());
        assertThat(first.ciphertext()).isNotEqualTo(second.ciphertext());
        // 둘 다 정상으로 풀리는지
        assertThat(cipher.decrypt("user", first.iv(), first.ciphertext())).contains(OPENAI_KEY);
        assertThat(cipher.decrypt("user", second.iv(), second.ciphertext())).contains(OPENAI_KEY);
    }

    @Test
    @DisplayName("1-3 정상: 암호문에는 원래 키가 그대로 보이지 않는다")
    void ciphertext_hidesPlain() {
        ApiKeyCipher.Encrypted enc = cipher.encrypt("user", OPENAI_KEY);

        assertThat(enc.ciphertext()).doesNotContain(OPENAI_KEY);
        assertThat(new String(Base64.getDecoder().decode(enc.ciphertext()))).doesNotContain(OPENAI_KEY);
    }

    // ===== 2. 꺼내면 안 되는 경우 → 빈 값(Optional.empty) =====

    @Test
    @DisplayName("2-1 거부: 다른 사용자 ID로는 복호화할 수 없다")
    void otherUser_empty() {
        // Given: user의 키
        ApiKeyCipher.Encrypted enc = cipher.encrypt("user", OPENAI_KEY);

        // When: admin이 같은 암호문을 꺼내려 함 (DB 값을 복사해 온 상황)
        Optional<String> plain = cipher.decrypt("admin", enc.iv(), enc.ciphertext());

        // Then: AAD(사용자 ID 꼬리표)가 달라서 실패
        assertThat(plain).isEmpty();
    }

    @Test
    @DisplayName("2-2 거부: 암호문을 조금이라도 바꾸면 복호화할 수 없다 (위변조)")
    void tamperedCiphertext_empty() {
        ApiKeyCipher.Encrypted enc = cipher.encrypt("user", OPENAI_KEY);

        Optional<String> plain = cipher.decrypt("user", enc.iv(), tamper(enc.ciphertext()));

        assertThat(plain).isEmpty();
    }

    @Test
    @DisplayName("2-3 거부: IV를 바꾸면 복호화할 수 없다")
    void tamperedIv_empty() {
        ApiKeyCipher.Encrypted enc = cipher.encrypt("user", OPENAI_KEY);

        Optional<String> plain = cipher.decrypt("user", tamper(enc.iv()), enc.ciphertext());

        assertThat(plain).isEmpty();
    }

    @Test
    @DisplayName("2-4 거부: 서버 키가 바뀌면 예전 암호문은 복호화할 수 없다")
    void otherServerKey_empty() {
        // Given: 원래 서버 키로 저장
        ApiKeyCipher.Encrypted enc = cipher.encrypt("user", OPENAI_KEY);

        // When: 키가 다른 서버에서 꺼내기
        ApiKeyCipher otherServer = new ApiKeyCipher(OTHER_KEY);
        Optional<String> plain = otherServer.decrypt("user", enc.iv(), enc.ciphertext());

        // Then: 에러로 서버가 죽지 않고 "미등록"처럼 빈 값
        assertThat(plain).isEmpty();
    }

    @Test
    @DisplayName("2-5 거부: 사용자 ID·IV·암호문 중 하나라도 null이면 빈 값")
    void nullInput_empty() {
        ApiKeyCipher.Encrypted enc = cipher.encrypt("user", OPENAI_KEY);

        assertThat(cipher.decrypt(null, enc.iv(), enc.ciphertext())).isEmpty();
        assertThat(cipher.decrypt("user", null, enc.ciphertext())).isEmpty();
        assertThat(cipher.decrypt("user", enc.iv(), null)).isEmpty();
    }

    @Test
    @DisplayName("2-6 거부: Base64 형식이 깨진 값이면 에러 대신 빈 값")
    void brokenBase64_empty() {
        ApiKeyCipher.Encrypted enc = cipher.encrypt("user", OPENAI_KEY);

        assertThat(cipher.decrypt("user", "@@@", enc.ciphertext())).isEmpty();
        assertThat(cipher.decrypt("user", enc.iv(), "@@@")).isEmpty();
    }

    // ===== 3. 서버 키 설정 검사 (서버 시작 단계) =====

    @Test
    @DisplayName("3-1 시작 실패: 서버 키가 Base64 형식이 아니면 IllegalStateException")
    void key_notBase64() {
        assertThatThrownBy(() -> new ApiKeyCipher("이건-base64가-아님!!"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Base64 형식");
    }

    @Test
    @DisplayName("3-2 시작 실패: 서버 키가 32바이트가 아니면 IllegalStateException")
    void key_wrongLength() {
        String key16 = Base64.getEncoder().encodeToString(new byte[16]);   // AES-128 길이

        assertThatThrownBy(() -> new ApiKeyCipher(key16))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32바이트");
    }

    @Test
    @DisplayName("3-3 정상: 키 앞뒤 공백·줄바꿈은 무시한다 (환경변수 복사 실수 대비)")
    void key_trimmed() {
        ApiKeyCipher withSpaces = new ApiKeyCipher("  " + KEY + "\n");

        ApiKeyCipher.Encrypted enc = withSpaces.encrypt("user", OPENAI_KEY);

        // 공백 없이 만든 cipher로도 풀림 = 같은 키로 인식
        assertThat(cipher.decrypt("user", enc.iv(), enc.ciphertext())).contains(OPENAI_KEY);
    }
}
