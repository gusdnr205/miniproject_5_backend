package com.aivle.bookapp.controller;

import com.aivle.bookapp.domain.User;
import com.aivle.bookapp.dto.LoginRequest;
import com.aivle.bookapp.dto.LoginResponse;
import com.aivle.bookapp.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// 정서윤: 기존 프론트 로그인 API 유지.
@RestController
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;
    @GetMapping("/user")
    public List<User> login(
            @RequestParam(value="ID") String userId,
            @RequestParam(value="PASSWORD") String password) {
        return userService.login(userId, password);
    }

    // 정서윤: 로그인 → JWT 발급. 기존 GET /user는 프론트 연동 전까지 유지
    @PostMapping("/login")
    public LoginResponse login(@RequestBody LoginRequest request) {
        return userService.issueToken(request.id(), request.password());
    }
}
