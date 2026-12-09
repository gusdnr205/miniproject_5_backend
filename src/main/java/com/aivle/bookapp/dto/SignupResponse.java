package com.aivle.bookapp.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

// 회원가입 성공 응답 (201)
public record SignupResponse(
        @JsonProperty("ID") String id,
        @JsonProperty("USER_NM") String userNm
) {}
