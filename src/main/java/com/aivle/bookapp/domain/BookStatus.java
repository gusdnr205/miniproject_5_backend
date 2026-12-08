package com.aivle.bookapp.domain;

// 도서 상태: 작성중 / 완료 (2개로 고정이라 테이블 대신 enum 사용)
public enum BookStatus {
    DRAFT,      // 작성중 (임시저장)
    PUBLISHED   // 완료
}