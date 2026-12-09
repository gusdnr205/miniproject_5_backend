package com.aivle.bookapp.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// 비밀번호 재설정 2단계: 코드 확인 + 새 비밀번호 {"ID","CODE","NEW_PASSWORD"}
public record PasswordResetConfirmRequest(
        @JsonProperty("ID")
        @NotBlank(message = "아이디를 입력하세요.")
        @Size(max = 50, message = "아이디가 너무 깁니다.")
        String id,

        @JsonProperty("CODE")
        @NotBlank(message = "인증코드를 입력하세요.")
        @Pattern(regexp = "^\\d{6}$", message = "인증코드는 숫자 6자리입니다.")
        String code,

        @JsonProperty("NEW_PASSWORD")
        @NotBlank(message = "새 비밀번호를 입력하세요.")
        @Size(min = 8, max = 64, message = "비밀번호는 8~64자입니다.")
        String newPassword
) {
    // 로그에 코드·비밀번호가 찍히지 않도록 자동 toString을 덮어씀
    @Override
    public String toString() {
        return "PasswordResetConfirmRequest[id=" + id + ", code=***, newPassword=***]";
    }
}
