package com.aivle.bookapp.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * 프론트 로그인용 사용자. 프론트(db.json)의 user 필드 이름(ID, USER_NM, PASSWORD, ...)에 JSON 이름을 맞춘다.
 * user는 H2 예약어라 테이블 이름은 users로 둔다.
 */
// 이은주: 프론트 ID 매핑과 사용자 필드 유지.
@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class User {

    @Id
    @Column(length = 50)
    @JsonProperty("ID")
    private String id;

    @Column(nullable = false, length = 50)
    @JsonProperty("USER_NM")
    private String userNm;

    // 응답에는 내보내지 않는다 (프론트는 ID, USER_NM만 사용)
    @Column(nullable = false)
    @JsonProperty(value = "PASSWORD", access = JsonProperty.Access.WRITE_ONLY)
    private String password;

    // 권한: "ADMIN"/"USER". 응답에만 내보내고 요청 Body로는 못 바꾸게 READ_ONLY
    // (회원가입 시 ROLE을 보내도 무시 → 기본값 USER)
    @Column(length = 10)
    @JsonProperty(value = "ROLE", access = JsonProperty.Access.READ_ONLY)
    private String role = "USER";

    @JsonProperty("CREATED_AT")
    private Instant createdAt;

    @JsonProperty("UPDATED_AT")
    private Instant updatedAt;

    // 비밀번호 재설정 이메일 받을 주소
    @JsonIgnore 
    @Column(unique = true, length = 254)
    private String email;

    // 회원 가입 시 작가가 주요 장르 3개 선택: genres 테이블의 ID ->user_genres 테이블
    @JsonIgnore 
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_genres", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "genre_id")
    private List<Long> preferredGenres = new ArrayList<>();

    // OpenAI API Key: AES_GCM 암호문과 IV만 저장. 평문 저장 금지
    @JsonIgnore
    @Column(length = 512)
    private String apiKeyCiphertext;

    @JsonIgnore 
    @Column(length = 24)
    private String apiKeyIv;

    @JsonIgnore 
    private Instant apiKeyUpdatedAt;

    // 비밀 번호 재설정: 6자리 코드의 해시, 만료 시간, 틀린 횟수, 마지막 발송 시각
    @JsonIgnore 
    private String resetCodeHash;

    @JsonIgnore 
    private Instant resetCodeExpiresAt;

    @JsonIgnore 
    private Integer resetCodeAttempts;

    @JsonIgnore 
    private Instant resetCodeSentAt;

    // 처음 저장될 때 가입일·수정일을 지금 시각으로 (Book과 같은 방식)
    @PrePersist
    public void onCreate() {
        // 정서윤 권한 규칙 유지: JSON 처리 후 null인 신규 계정도 USER로 저장.
        if (this.role == null) this.role = "USER";
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    // 수정될 때마다 수정일을 지금 시각으로
    @PreUpdate
    public void onUpdate() {
        this.updatedAt = Instant.now();
    }
}
