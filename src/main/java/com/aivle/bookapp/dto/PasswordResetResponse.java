package com.aivle.bookapp.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

// 비밀번호 재설정 응답 {"MESSAGE": "..."}
public record PasswordResetResponse(
        @JsonProperty("MESSAGE") String message
) {
}
