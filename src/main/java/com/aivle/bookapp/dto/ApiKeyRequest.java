package com.aivle.bookapp.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ApiKeyRequest(
    @JsonProperty("API_KEY")
    @NotBlank(message = "API Key를 입력하세요.")
    @Size(max = 300, message = "API Key가 너무 깁니다.")
    String apiKey
) {
    @Override 
    public String toString() {
        return "ApiKeyRequest[apiKey=***]";
    }
    
}
