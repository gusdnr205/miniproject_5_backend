package com.aivle.bookapp.domain;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;

import java.time.Instant;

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
