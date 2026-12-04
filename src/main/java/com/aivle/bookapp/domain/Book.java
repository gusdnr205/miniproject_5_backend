package com.aivle.bookapp.domain;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "books")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Book {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JsonProperty(value="ID", access=JsonProperty.Access.READ_ONLY)
    private Long id;

    @Column(nullable=false, length=100)
    @NotBlank(message = "제목은 필수입니다.")
    @JsonProperty(value="TITLE")
    private String title;

    @Column(nullable=false)
    @NotBlank(message="저자는 필수입니다.")
    @JsonProperty(value="AUTHOR_NM")
    private String authorNm;

    @Column
    @JsonProperty(value="AUTHOR_ID")
    private String authorId;

    @Column(nullable=false, length=1000) @NotBlank(message="내용은 필수입니다")
    @JsonProperty(value="CONTENT")
    private String content;

    @Column @NotNull
    @JsonProperty(value="GENRE")
    private Long genre;

    @Column(columnDefinition="TEXT")
    @JsonProperty(value="COVER_IMAGE_URL")
    private String coverImageUrl;

    @Column @JsonProperty(value="CREATED_AT", access=JsonProperty.Access.READ_ONLY)
    private LocalDateTime createdAt;

    @Column @JsonProperty(value="UPDATED_AT", access=JsonProperty.Access.READ_ONLY)
    private LocalDateTime updatedAt;

    @PrePersist
    public void stampNew() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    public void stampUpdate() {
        LocalDateTime now = LocalDateTime.now();
        this.updatedAt = now;
    }
}
