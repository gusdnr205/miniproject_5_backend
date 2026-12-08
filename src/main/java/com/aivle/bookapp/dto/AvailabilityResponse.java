package com.aivle.bookapp.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

// 아이디 중복 확인 응답 {"AVAILABLE": true}
public record AvailabilityResponse(
        @JsonProperty("AVAILABLE") boolean available
) {}