package com.aivle.bookapp.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * 도서 Entity.
 * - Java 필드는 camelCase, JSON 이름은 설계서(대문자 스네이크)에 맞춰 @JsonProperty로 지정
 * - @Data / @ToString 미사용: 수 MB짜리 COVER_IMAGE_URL이 로그에 찍히는 것을 방지
 */
@Entity
@Table(name = "books")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Book {

    // READ_ONLY: 응답에는 나가지만, 요청에 들어온 ID는 무시 (POST 덮어쓰기 방지)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JsonProperty(value = "ID", access = JsonProperty.Access.READ_ONLY)
    private Long id;

    @NotBlank(message = "제목은 필수입니다.")
    @Column(nullable = false, length = 200)
    @JsonProperty("TITLE")
    private String title;

    // TODO(팀 확인): AUTHOR_NM, AUTHOR_ID에 @NotBlank를 붙일지
    @NotBlank(message = "저자명은 필수입니다.")
    @Column(nullable = false, length = 50)
    @JsonProperty("AUTHOR_NM")
    private String authorNm;

    @NotBlank(message = "작성자 아이디는 필수입니다.")
    @Column(nullable = false, length = 50)
    @JsonProperty("AUTHOR_ID")
    private String authorId;

    // 긴 본문 가능 → 길이 제한 없는 CLOB
    @Lob
    @JsonProperty("CONTENT")
    private String content;

    // AI 표지 Data URL(base64, 수 MB 가능) → 길이 제한 없는 CLOB. 표지가 없으면 ""
    @Lob
    @Column(nullable = false)
    @JsonProperty("COVER_IMAGE_URL")
    private String coverImageUrl;

    // 장르 코드(1~29). TODO(팀 확인): 범위 검증(@Min/@Max) 여부
    @JsonProperty("GENRE")
    private Integer genre;

    // 서버가 자동 세팅. 클라이언트 값은 무시(READ_ONLY). 예: "2026-11-20T09:00:00.000Z"
    @Column(nullable = false, updatable = false)
    @JsonProperty(value = "CREATED_AT", access = JsonProperty.Access.READ_ONLY)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSX", timezone = "UTC")
    private Instant createdAt;

    @Column(nullable = false)
    @JsonProperty(value = "UPDATED_AT", access = JsonProperty.Access.READ_ONLY)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSX", timezone = "UTC")
    private Instant updatedAt;

    /** 처음 저장(INSERT) 직전에 JPA가 자동 호출 */
    @PrePersist
    void onCreate() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        this.createdAt = now;
        this.updatedAt = now;
        if (this.coverImageUrl == null) {
            this.coverImageUrl = "";
        }
    }

    /** 수정(UPDATE) 직전에 JPA가 자동 호출 */
    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now().truncatedTo(ChronoUnit.MILLIS);
    }
}
