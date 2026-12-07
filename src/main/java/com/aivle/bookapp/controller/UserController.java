package com.aivle.bookapp.controller;

import com.aivle.bookapp.domain.User;
import com.aivle.bookapp.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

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
}
