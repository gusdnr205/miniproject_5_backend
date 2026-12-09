package com.aivle.bookapp.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ApiKeyResponse(
    @JsonProperty("API_KEY") String apiKey
) {
    @Override 
    public String toString() {
        return "ApiKeyResponse[apiKey=***]";
    }
    
}
