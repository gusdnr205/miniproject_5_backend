package com.aivle.bookapp.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

// 이승석: 오류 응답 통일 구현 유지.
@RestControllerAdvice
public class GlobalExceptionHandler {

    // ID에 맞는 책을 찾을 수 없음.
    @ExceptionHandler(BookNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleBookNotFound(
            BookNotFoundException e
    ) {
        return createErrorResponse(
                HttpStatus.NOT_FOUND,   // 404
                "BOOK_NOT_FOUND",
                e.getMessage(),
                Map.of()
        );
    }

    // 로그인 시 멤버ID 찾을 수 없음 / 비밀번호 불일치
    @ExceptionHandler(MemberNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleMemberNotFound(
            MemberNotFoundException e
    ) {
        return createErrorResponse(
                HttpStatus.UNAUTHORIZED,    // 401
                "MEMBER_NOT_FOUND",
                e.getMessage(),
                Map.of()
        );
    }

    // Valid 실패 (형식 오류)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(
            MethodArgumentNotValidException e
    ) {
        Map<String, String> details = new LinkedHashMap<>();

        e.getBindingResult().getFieldErrors().forEach(error ->
                details.put(error.getField(), error.getDefaultMessage())
        );

        return createErrorResponse(
                HttpStatus.BAD_REQUEST,     // 400
                "VALIDATION_ERROR",
                "입력값이 올바르지 않습니다.",
                details
        );
    }

    // 로그인 시도 실패 5회
    @ExceptionHandler(TooManyRequestsException.class)
    public ResponseEntity<ApiErrorResponse> handleTooManyRequests(
            TooManyRequestsException e
    ) {
        return createErrorResponse(
                HttpStatus.TOO_MANY_REQUESTS,   // 429
                "TOO_MANY_REQUESTS",
                e.getMessage(),
                Map.of()
        );
    }

    // 세션 만료됨 / 로그인 정보 없음
    @ExceptionHandler(SessionExpiredException.class)
    public ResponseEntity<ApiErrorResponse> handleSessionExpired(
            SessionExpiredException e
    ) {
        return createErrorResponse(
                HttpStatus.UNAUTHORIZED,    // 401
                "SESSION_EXPIRED",
                e.getMessage(),
                Map.of()
        );
    }

    // 권한 없음 (수정, 삭제 등)
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiErrorResponse> handleAccessDenied(
            AccessDeniedException e
    ) {
        return createErrorResponse(
                HttpStatus.FORBIDDEN,       // 403
                "ACCESS_DENIED",
                e.getMessage(),
                Map.of()
        );
    }

    // OpenAI API key 오류
    @ExceptionHandler(InvalidImageApiKeyException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidApiKey(
            InvalidImageApiKeyException e
    ) {
        return createErrorResponse(
                HttpStatus.BAD_REQUEST,       // 400
                "INVALID_IMAGE_API_KEY",
                e.getMessage(),
                Map.of()
        );
    }

    // 외부 서비스 에러
    @ExceptionHandler(ExternalServiceErrorException.class)
    public ResponseEntity<ApiErrorResponse> handleExternalServiceErrorException(
            ExternalServiceErrorException e
    ) {
        return createErrorResponse(
                HttpStatus.BAD_GATEWAY,     // 502
                "EXTERNAL_SERVICE_ERROR",
                e.getMessage(),
                Map.of()
        );
    }
    
    // 한서진: 아이디/이메일 중복 -> 409 (code: DUPLICATE_ID / DUPLICATE_EMAIL)
    @ExceptionHandler(DuplicateUserException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicateUser(
            DuplicateUserException e
    ) {
        return createErrorResponse(
                HttpStatus.CONFLICT,        // 409
                e.getCode(),
                e.getMessage(),
                Map.of()
        );
    }

    // 한서진: @Valid로 못 잡는 입력 오류 -> 기존 검증 오류와 같은 400 VALIDATION_ERROR 형식
    @ExceptionHandler(InvalidFieldException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidField(
            InvalidFieldException e
    ) {
        return createErrorResponse(
                HttpStatus.BAD_REQUEST,     // 400
                "VALIDATION_ERROR",
                "입력값이 올바르지 않습니다.",
                Map.of(e.getField(), e.getMessage())
        );
    }

     // 한서진: 비밀번호 재설정 코드 틀림/만료 → 400
    @ExceptionHandler(InvalidResetCodeException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidResetCode(
            InvalidResetCodeException e
    ) {
        return createErrorResponse(
                HttpStatus.BAD_REQUEST,     // 400
                "INVALID_RESET_CODE",
                e.getMessage(),
                Map.of()
        );
    }

    // 그 외의 에러 핸들링
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpectedException(
            Exception e
    ) {
        return createErrorResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,   // 500
                "INTERNAL_SERVER_ERROR",
                "서버 내부 오류가 발생했습니다.",
                Map.of()
        );
    }


    private ResponseEntity<ApiErrorResponse> createErrorResponse(
            HttpStatus status,
            String code,
            String message,
            Map<String, String> details
    ) {
        ApiErrorResponse body = new ApiErrorResponse(
                status.value(),
                code,
                message,
                details
        );

        return ResponseEntity.status(status).body(body);
    }
}
