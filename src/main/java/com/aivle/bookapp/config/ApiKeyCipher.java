package com.aivle.bookapp.config;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Optional;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class ApiKeyCipher {

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int IV_BYTES = 12; //GCM 권장 IV 길이
    private static final int TAG_BITS = 128;

    private final SecretKey key;
    private final SecureRandom random = new SecureRandom();

    // 암호화 결과: IV와 암호문 둘다 Base64 문자열
    public record Encrypted(String iv, String ciphertext) {
    }

    public ApiKeyCipher(@Value("${app.crypto-key}") String base64Key) { // base64Key에 app.crypto-key의 값을 넣어준다
        byte[] raw;
        try{
            raw = Base64.getDecoder().decode(base64Key.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("APP_CRYPTO_KEY는 Base64 형식이어야 합니다.");
        }
        if (raw.length != 32) {
            throw new IllegalStateException("APP_CRYPTO_KEY는 32바이트 키를 Base64로 인코딩한 값이어야 합니다.");
        }
        this.key = new SecretKeySpec(raw, "AES");
    }

    public Encrypted encrypt(String userId, String plain) {
        byte[] iv = new byte[IV_BYTES];
        random.nextBytes(iv); // 매번 새로운 랜덤 IV
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            cipher.updateAAD(userId.getBytes(StandardCharsets.UTF_8)); // 이 사용자 전용 꼬리표
            byte[] encrypted = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            
            return new Encrypted(b64(iv), b64(encrypted));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("API Key 암호화 실패");
        }
    }

    // 등록 실패하면 empty -> 호출하는 쪽에서 미등록 처리
    // 실패: 키가 바뀜, 위변조, 다른 사용자
    public Optional<String> decrypt(String userId, String ivB64, String ciphertextB64) {
        if (userId == null || ivB64 == null || ciphertextB64 == null ) {
            return Optional.empty();
        }
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, key,
                new GCMParameterSpec(TAG_BITS, Base64.getDecoder().decode(ivB64)));
            cipher.updateAAD(userId.getBytes(StandardCharsets.UTF_8));
            byte[] plain = cipher.doFinal(Base64.getDecoder().decode(ciphertextB64));

            return Optional.of(new String(plain, StandardCharsets.UTF_8));
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
    
    private static String b64(byte[] bytes) {
        return Base64.getEncoder().encodeToString(bytes);
    }
}
