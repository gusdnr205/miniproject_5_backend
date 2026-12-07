package com.aivle.bookapp.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

// LoginResponse.java : 로그인 성공 시 돌려줄 JSON. 프론트는 token을 저장해 두고 매 요청에 보냄
public record LoginResponse(
        String token,
        @JsonProperty("ID") String id,
        @JsonProperty("USER_NM") String userNm,
        String role
) {}