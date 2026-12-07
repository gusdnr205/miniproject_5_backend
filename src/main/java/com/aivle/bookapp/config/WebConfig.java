package com.aivle.bookapp.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        // [담당자 원본 설정 조정 / 사용자 선택 5B]
        // 원 담당: 이승석. 사용자가 전체 Origin 허용을 선택하여 wildcard를 유지한다.
        // wildcard와 함께 사용할 수 없는 allowCredentials(true)는 제거한다.
        // 트레이드오프: 쿠키/세션 인증을 도입하면 허용 Origin과 credentials를 재검토한다.
        registry.addMapping("/**")
                .allowedOrigins("*")
                .allowedMethods("GET", "POST", "PATCH", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .maxAge(3600);
    }
}
