package com.aivle.bookapp.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

// 회원가입 요청 {"ID","PASSWORD","USER_NM","EMAIL","GENRES":[1,2,3],"API_KEY"(선택)}
public record SignupRequest(
        @JsonProperty("ID")
        @NotBlank(message = "아이디를 입력하세요.")
        @Pattern(regexp = "^[a-zA-Z0-9_]{4,20}$", message = "아이디는 영문·숫자·_ 4~20자입니다.")
        String id,

        @JsonProperty("PASSWORD")
        @NotBlank(message = "비밀번호를 입력하세요.")
        @Size(min = 8, max = 64, message = "비밀번호는 8~64자입니다.")
        String password,

        @JsonProperty("USER_NM")
        @NotBlank(message = "이름을 입력하세요.")
        @Size(max = 50, message = "이름은 50자 이하입니다.")
        String userNm,

        @JsonProperty("EMAIL")
        @NotBlank(message = "이메일을 입력하세요.")
        @Email(message = "이메일 형식이 올바르지 않습니다.")
        @Size(max = 254, message = "이메일이 너무 깁니다.")
        String email,

        @JsonProperty("GENRES")
        @NotNull(message = "주요 장르를 선택하세요.")
        @Size(min = 3, max = 3, message = "주요 장르는 정확히 3개 선택해야 합니다.")
        List<Long> genres,

        @JsonProperty("API_KEY")
        @Size(max = 300, message = "API Key가 너무 깁니다.")
        String apiKey          // 선택 항목: 없거나 빈 값이면 등록하지 않음
) {
    // 로그에 비밀번호·API Key가 찍히지 않도록 자동 toString을 덮어씀
    @Override
    public String toString() {
        return "SignupRequest[id=" + id + ", userNm=" + userNm + ", genres=" + genres + "]";
    }
}
