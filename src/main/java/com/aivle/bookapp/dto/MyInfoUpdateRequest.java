package com.aivle.bookapp.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

// 마이페이지 정보 수정 (PATCH). 모든 필드 선택 → null이면 그 필드는 안 바꿈
// 비밀번호 변경은 CURRENT_PASSWORD + NEW_PASSWORD를 함께 보낼 때만
public record MyInfoUpdateRequest(
    @JsonProperty("USER_NM")
    @Size(max = 50, message = "이름은 50자 이하입니다")
    String userNm,

    @JsonProperty("EMAIL")
    @Email(message = "이메일 형식이 올바르지 않습니다.")
    @Size(max = 254, message = "이메일이 너무 깁니다.")
    String email,

    @JsonProperty("GENRES")
    List<Long> genres, // 일단 임의로 정확히 장르 3개만 검사하는 거로 설정함

    @JsonProperty("CURRENT_PASSWORD")
    String currentPassword,

    @JsonProperty("NEW_PASSWORD")
    @Size(min = 8, max =64, message = "비밀번호는 8 - 64자입니다.")
    String newPassword
) {
    @Override 
    public String toString() {
        return "MyInfoUpdateRequest[userNm=" + userNm + ", genres=" + genres 
        + ", passwordChange=" + (newPassword != null) + "]";
    }
    
}
