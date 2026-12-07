package com.aivle.bookapp.domain;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

// 최연진: 필드·길이 검증·LocalDateTime 채택.
@Entity
@Table(name = "books")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Book {

    // 책 번호 (자동 증가). 서버가 정하므로 요청으로 들어온 값은 무시
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JsonProperty(value = "ID", access = JsonProperty.Access.READ_ONLY)
    private Long id;

    // 제목 (필수, 최대 100자)
    @Column(nullable = false, length = 100)
    @NotBlank(message = "제목은 필수입니다.")
    @Size(max = 100, message = "제목은 100자 이하로 입력해 주세요.")
    @JsonProperty("TITLE")
    private String title;

    // 작가 이름 (화면에 보이는 이름)
    @JsonProperty("AUTHOR_NM")
    private String authorNm;

    // 작성자 아이디 (로그인한 사용자, 권한 확인용)
    @JsonProperty("AUTHOR_ID")
    private String authorId;

    // 책 소개 (필수, 최대 1000자)
    @Column(nullable = false, length = 1000)
    @NotBlank(message = "책 소개는 필수입니다.")
    @Size(max = 1000, message = "책 소개는 1000자 이하로 입력해 주세요.")
    @JsonProperty("CONTENT")
    private String content;

    // 장르 번호 (필수)
    @Column(nullable = false)
    @NotNull(message = "장르는 필수입니다.")
    @JsonProperty("GENRE")
    private Long genre;

    // AI 표지 이미지 (base64 Data URL이라 매우 길어서 TEXT로 저장)
    @Column(columnDefinition = "TEXT")
    @JsonProperty("COVER_IMAGE_URL")
    private String coverImageUrl;

    // 등록일 (서버가 자동 기록, 요청으로 들어온 값은 무시)
    @Column(nullable = false, updatable = false)
    @JsonProperty(value = "CREATED_AT", access = JsonProperty.Access.READ_ONLY)
    private LocalDateTime createdAt;

    // 수정일 (서버가 자동 기록, 요청으로 들어온 값은 무시)
    @Column(nullable = false)
    @JsonProperty(value = "UPDATED_AT", access = JsonProperty.Access.READ_ONLY)
    private LocalDateTime updatedAt;

    // 처음 저장될 때 등록일·수정일을 지금 시각으로
    @PrePersist
    public void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    // 수정될 때마다 수정일을 지금 시각으로
    @PreUpdate
    public void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}