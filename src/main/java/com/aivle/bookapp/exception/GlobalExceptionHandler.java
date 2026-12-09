package com.aivle.bookapp.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

// 이승석: 오류 응답 통일 구현 유지.
@RestControllerAdvice
public class GlobalExceptionHandler {

    // 외부 API 요청 URL·인증키·원문 오류는 응답에 노출하지 않는다.
    @ExceptionHandler(InsightsException.class)
    public ResponseEntity<ApiErrorResponse> handleInsights(InsightsException e) {
        return createErrorResponse(e.status(), "INSIGHTS_ERROR", e.getMessage(), Map.of());
    }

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

    // 로그인 시 ID - 비밀번호 불일치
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

    // RequestParam 누락
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiErrorResponse> handleMissingServletRequestParameter(
            MissingServletRequestParameterException e
    ) {
        return createErrorResponse(
                HttpStatus.BAD_REQUEST,     // 400
                "MISSING_REQUEST_PARAM",
                "필수 입력 RequestParam이 누락되었습니다.",
                Map.of(e.getParameterName(), e.getMessage())
        );
    }

    // 수동 Valid - 입력값 오류 범용 (로그인 id/pw 미입력, 책 수정 시 제목/내용 길이 제한)
    @ExceptionHandler(InvalidFieldException.class)
    public ResponseEntity<ApiErrorResponse> handleIllegalArgument(
            InvalidFieldException e
    ) {
        return createErrorResponse(
                HttpStatus.BAD_REQUEST,     // 400
                "VALIDATION_ERROR",
                "입력값이 올바르지 않습니다.",
                Map.of(e.getFieldName().toLowerCase(Locale.ROOT), e.getMessage())
        );
    }

    // @Valid 실패 (형식 오류)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(
            MethodArgumentNotValidException e
    ) {
        Map<String, String> details = new LinkedHashMap<>();

        e.getBindingResult().getFieldErrors().forEach(error ->
                details.put(error.getField().toLowerCase(Locale.ROOT), error.getDefaultMessage())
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

    /* [한서진 – 보존] main 병합으로 이승석님의 InvalidFieldException 핸들러(위 handleIllegalArgument)와 중복되어 비활성화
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
    */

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

    // 장르 ID 범위 벗어남
    @ExceptionHandler(GenreNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleGenreNotFound(
            GenreNotFoundException e
    ) {
        return createErrorResponse(
                HttpStatus.BAD_REQUEST,     // 400
                "VALIDATION_ERROR",
                "입력값이 올바르지 않습니다.",
                Map.of("genre", "선택한 장르를 찾을 수 없습니다. 장르를 다시 선택해 주세요.")
        );
    }

    // 서비스에서 직접 입력한 에러
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiErrorResponse> handleResponseStatus(
            ResponseStatusException e
    ) {
        return createErrorResponse(
                HttpStatus.valueOf(e.getStatusCode().value()),
                "CUSTOM_ERROR",
                e.getMessage(),
                Map.of()
        );
    }

    // 정서윤님 제보: id, genre 타입 불일치 (Long 변환 불가)
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse> handleMethodArgumentTypeMismatch(
            MethodArgumentTypeMismatchException e
    ) {
        return createErrorResponse(
                HttpStatus.BAD_REQUEST,     // 400
                "VALIDATION_ERROR",
                "입력값의 형식이 올바르지 않습니다.",
                Map.of(e.getName().toLowerCase(Locale.ROOT), "입력값은 " + getFriendlyTypeName(e.getRequiredType()) + " 형식이어야 합니다.")
        );
    }

    // 정서윤님 제보: 깨진 JSON, JSON body 누락, 필드 형식 불일치
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleHttpMessageNotReadable(
            HttpMessageNotReadableException e
    ) {
        return createErrorResponse(
                HttpStatus.BAD_REQUEST,     // 400
                "HTTP_NOT_READABLE",
                "HTTP 입력을 읽을 수 없습니다.",
                Map.of()
        );
    }

    // 정서윤님 제보: 없는 메서드 시도
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiErrorResponse> handleHttpRequestMethodNotSupported(
            HttpRequestMethodNotSupportedException e
    ) {
        return createErrorResponse(
                HttpStatus.METHOD_NOT_ALLOWED,      // 405
                "METHOD_NOT_AVAILABLE",
                "사용 불가능한 메서드입니다.",
                Map.of()
        );
    }

    // 정서윤님 제보: 없는 주소 ----- 백엔드 테스트용. 프론트에서는 도서 목록 페이지로 리디렉팅하는 라우터 추가함.
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNoResourceFound(
            NoResourceFoundException e
    ) {
        return createErrorResponse(
                HttpStatus.NOT_FOUND,       // 404
                "NO_SUCH_PATH",
                "존재하지 않는 페이지입니다.",
                Map.of()
        );
    }

    // 정서윤님 제보: JSON이 아닌 Body
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiErrorResponse> handleHttpMediaTypeNotSupported (
            HttpMediaTypeNotSupportedException e
    ) {
        return createErrorResponse(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,      // 415
                "UNSUPPORTED_MEDIA_TYPE",
                "지원하지 않는 HTTP 타입입니다.",
                Map.of()
        );
    }

    // 완료 저장 시 필수값 누락
    @ExceptionHandler(BookValidationException.class)
    public ResponseEntity<ApiErrorResponse> handleBookValidation(BookValidationException e) {
        return createErrorResponse(
                HttpStatus.BAD_REQUEST,   // 400
                "BOOK_VALIDATION_FAILED",
                e.getMessage(),
                Map.of()
        );
    }

    // ##############################################
    // ### 다른 에러 추가하실 때는 이 위로 추가해주세요 ###
    // ##############################################
    // 그 외의 에러 핸들링
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpectedException(
            Exception e
    ) {
        log.error("예상치 못한 서버 오류가 발생했습니다. ", e);

        return createErrorResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,   // 500
                "INTERNAL_SERVER_ERROR",
                "서버 내부 오류가 발생했습니다.",
                Map.of(e.getClass().getName(), e.getMessage() == null ? "" : e.getMessage())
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

    private static final Logger log =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private String getFriendlyTypeName(Class<?> requiredType) {
        if (requiredType == null) return "올바른";
        if (requiredType == Long.class || requiredType == long.class
                || requiredType == Integer.class || requiredType == int.class) { return "숫자"; }
        if (requiredType == LocalDate.class || requiredType == LocalDateTime.class) { return "날짜"; }
        return "올바른";
    }
}
