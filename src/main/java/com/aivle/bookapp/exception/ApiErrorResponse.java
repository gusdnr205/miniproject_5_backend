package com.aivle.bookapp.exception;

import java.util.Map;

public record ApiErrorResponse(
        int status,
        String code,
        String message,
        Map<String, String> details
) {}