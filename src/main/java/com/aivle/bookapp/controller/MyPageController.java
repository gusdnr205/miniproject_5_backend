package com.aivle.bookapp.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.aivle.bookapp.dto.MyInfoResponse;
import com.aivle.bookapp.dto.MyInfoUpdateRequest;
import com.aivle.bookapp.service.AccountService;
import com.aivle.bookapp.dto.ApiKeyRequest;
import com.aivle.bookapp.dto.ApiKeyResponse;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PutMapping;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController 
@RequiredArgsConstructor 
@RequestMapping("/users/me")
public class MyPageController {

    private final AccountService accountService;

    @GetMapping 
    public MyInfoResponse getMyInfo(@RequestAttribute("loginId") String loginId) {
        return accountService.getMyInfo(loginId);
    }

    @PatchMapping 
    public MyInfoResponse updateMyInfo(@RequestAttribute("loginId") String loginId, 
                                        @Valid @RequestBody MyInfoUpdateRequest request ) {
        return accountService.updateMyInfo(loginId, request);
    }

    // API Key 등록·변경: PUT /users/me/api-key {"API_KEY":"..."} → 200 내 정보(키는 마스킹)
    @PutMapping("/api-key")
    public MyInfoResponse saveApiKey(@RequestAttribute("loginId") String loginId,
                                     @Valid @RequestBody ApiKeyRequest request) {
        return accountService.saveApiKey(loginId, request.apiKey());
    }

    // API Key 삭제: DELETE /users/me/api-key → 204 (본문 없음)
    @DeleteMapping("/api-key")
    public ResponseEntity<Void> deleteApiKey(@RequestAttribute("loginId") String loginId) {
        accountService.deleteApiKey(loginId);
        return ResponseEntity.noContent().build();
    }

    // 원문 키 조회(표지 생성 탭 자동 채우기용). 브라우저나 프록시가 응답을 저장하지 않도록 no-store
    @GetMapping("/api-key")
    public ResponseEntity<ApiKeyResponse> getApiKey(@RequestAttribute("loginId") String loginId) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(accountService.getDecryptedApiKey(loginId));
    }
    
}
