package com.aivle.bookapp.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// 비밀번호 재설정 1단계: 인증코드 메일 요청 {"ID","EMAIL"}
public record PasswordResetRequest(
        @JsonProperty("ID")
        @NotBlank(message = "아이디를 입력하세요.")
        @Size(max = 50, message = "아이디가 너무 깁니다.")
        String id,

        @JsonProperty("EMAIL")
        @NotBlank(message = "이메일을 입력하세요.")
        @Email(message = "이메일 형식이 올바르지 않습니다.")
        @Size(max = 254, message = "이메일이 너무 깁니다.")
        String email
) {
}
