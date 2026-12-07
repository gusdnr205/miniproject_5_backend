package com.aivle.bookapp.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class LoginFilter extends OncePerRequestFilter {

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
         String loginId = request.getHeader("X-USER-ID");
         if (loginId == null || loginId.isBlank()) {
             response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
             response.setContentType("application/json;charset=UTF-8");
             response.getWriter().write("{\"status\":401,\"code\":\"SESSION_EXPIRED\",\"message\":\"세션 정보 만료됨. 재로그인 필요\",\"details\":{}}");
             return;
         }
         request.setAttribute("loginId", loginId);
         filterChain.doFilter(request, response);
    }


}
