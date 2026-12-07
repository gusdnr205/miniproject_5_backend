package com.aivle.bookapp.config;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

// 정서윤: 도서 수정·삭제 요청의 JWT 검증(인증). 토큰 없음·위조·만료 → 401, 통과 시 loginId·role 전달
@Component
@RequiredArgsConstructor
public class LoginFilter extends OncePerRequestFilter {

    private final JwtProvider jwtProvider;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        boolean isBookApi = request.getRequestURI().startsWith("/books/");
        boolean isEditMethod = "PATCH".equals(request.getMethod()) || "DELETE".equals(request.getMethod());
        return !(isBookApi && isEditMethod);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        Claims claims = null;
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);         // 앞의 "Bearer "(7글자) 떼고 토큰만
            claims = jwtProvider.parseClaims(token);    // 위조·만료면 null
        }

        // 토큰이 없거나 가짜·만료 → 여기서 401 (Controller까지 안 감)
        if (claims == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"status\":401,\"code\":\"SESSION_EXPIRED\",\"message\":\"세션 정보 만료됨. 재로그인 필요\",\"details\":{}}");
            return;
        }

        // 통과 → 토큰 속 ID와 role을 요청에 붙여서 Controller로 넘김
        request.setAttribute("loginId", claims.getSubject());
        request.setAttribute("role", claims.get("role", String.class));
        filterChain.doFilter(request, response);
    }
}
