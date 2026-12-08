package com.aivle.bookapp.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

// LoginRequest.java : 프론트가 보내는 로그인 JSON {"ID": "...", "PASSWORD": "..."}
// 대문자 키는 기존 User와 똑같이 @JsonProperty로 맞춤
public record LoginRequest(
        @JsonProperty("ID") String id,
        @JsonProperty("PASSWORD") String password
) {}