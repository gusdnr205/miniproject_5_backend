package com.aivle.bookapp.controller;

import com.aivle.bookapp.dto.AvailabilityResponse;
import com.aivle.bookapp.dto.SignupRequest;
import com.aivle.bookapp.dto.SignupResponse;
import com.aivle.bookapp.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// 회원가입 API (인증 불필요). 팀원 UserController와 분리
@RestController
@RequiredArgsConstructor
public class SignupController {

    private final AccountService accountService;

    // 아이디 중복 확인: GET /users/exists?ID=newuser → {"AVAILABLE": true}
    // ID 누락 시 Spring 기본 예외(→ 현재 500) 대신 서비스에서 400으로 처리하려고 required=false
    @GetMapping("/users/exists")
    public AvailabilityResponse checkId(@RequestParam(value = "ID", required = false) String id) {
        return accountService.checkIdAvailable(id);
    }

    // 회원가입: POST /users → 201 {"ID","USER_NM"}
    @PostMapping("/users")
    public ResponseEntity<SignupResponse> signup(@Valid @RequestBody SignupRequest request) {
        SignupResponse saved = accountService.signup(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }
}