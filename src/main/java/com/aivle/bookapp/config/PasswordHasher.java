package com.aivle.bookapp.config;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import org.springframework.stereotype.Component;

@Component 
public class PasswordHasher {

    private static final String PREFIX = "pbkdf2";
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int ITERATIONS = 210_000;
    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;

    private final SecureRandom random = new SecureRandom();

    // 평문을 저장용 해시 문자열로
    public String hash(String raw) {
        byte[] salt = new byte[SALT_BYTES];
        random.nextBytes(salt);
        byte[] hash = pbkdf2(raw, salt, ITERATIONS);

        return PREFIX + "$" +ITERATIONS + "$"+ b64(salt) +"$" + b64(hash);
    }
    // pbkdf2()와 b64()메서드는 최하단에 정의해둔다


    // 입력한 평문이 저장된 해시와 같은지 확인
    public boolean matches(String raw, String stored) {
        if (raw == null || !isHashed(stored)) {
            return false;
        }

        String[] parts = stored.split("\\$");
        if (parts.length != 4) {
            return false;
        }

        try {
            int iterations = Integer.parseInt(parts[1]);
            byte[] salt = Base64.getDecoder().decode(parts[2]);
            byte[] expected = Base64.getDecoder().decode(parts[3]);
            byte[] actual = pbkdf2(raw, salt, iterations);

            return MessageDigest.isEqual(expected, actual); 
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
    // isHashed() 메서드는 아래에 정의해둔다.

    /* 메서드 정의 모음 */
    public boolean isHashed(String stored) {
        return stored != null && stored.startsWith(PREFIX+"$");
    } // (stored != null) && (stored.startsWith(PREFIX+"$")) 동치

private byte[] pbkdf2(String raw, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(raw.toCharArray(), salt, iterations, KEY_BITS);
        try {
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("비밀번호 해시 처리 실패", e);
        } finally {
            spec.clearPassword();                     // 메모리에 남은 평문 지우기
        }
    }

    private static String b64(byte[] bytes) {
        return Base64.getEncoder().encodeToString(bytes);
    }

}
