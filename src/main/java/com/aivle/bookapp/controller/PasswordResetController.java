package com.aivle.bookapp.controller;

import com.aivle.bookapp.dto.PasswordResetConfirmRequest;
import com.aivle.bookapp.dto.PasswordResetRequest;
import com.aivle.bookapp.dto.PasswordResetResponse;
import com.aivle.bookapp.service.PasswordResetService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// 비밀번호 재설정 API (로그인 전에 쓰므로 인증 불필요 → LoginFilter 대상 아님)
@RestController
@RequiredArgsConstructor
@RequestMapping("/password-reset")
public class PasswordResetController {

    private final PasswordResetService passwordResetService;

    // 1단계: POST /password-reset/request {"ID","EMAIL"}
    // 계정이 있든 없든 같은 200 메시지 (60초 안에 재요청 429, 메일 실패 502는 예외 처리기가 담당)
    @PostMapping("/request")
    public PasswordResetResponse request(@Valid @RequestBody PasswordResetRequest request) {
        passwordResetService.requestCode(request.id(), request.email());
        return new PasswordResetResponse("입력한 정보와 일치하는 계정이 있으면 인증코드를 메일로 보냈습니다.");
    }

    // 2단계: POST /password-reset/confirm {"ID","CODE","NEW_PASSWORD"} → 200 / 400 INVALID_RESET_CODE
    @PostMapping("/confirm")
    public PasswordResetResponse confirm(@Valid @RequestBody PasswordResetConfirmRequest request) {
        passwordResetService.confirm(request.id(), request.code(), request.newPassword());
        return new PasswordResetResponse("비밀번호가 변경되었습니다. 새 비밀번호로 로그인하세요.");
    }
}
