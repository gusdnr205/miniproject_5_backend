package com.aivle.bookapp.dto;

import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

// 마이페이지 조회 응답. API Key 원문은 절대 담지 않고 마스킹 값·등록 여부만

public record MyInfoResponse(
    @JsonProperty("ID") String id,
    @JsonProperty("USER_NM") String userNm,
    @JsonProperty("EMAIL") String email,
    @JsonProperty("GENRES") List<Long> genres,
    @JsonProperty("HAS_API_KEY") boolean hasApiKey,
    @JsonProperty("API_KEY_MASKED") String apiKeyMasked,
    @JsonProperty("API_KEY_UPDATED_AT") Instant apiKeyUpdatedAt
) {} 
    
