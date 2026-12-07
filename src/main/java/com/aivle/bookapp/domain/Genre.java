package com.aivle.bookapp.domain;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// 정서윤: 장르 ID 자동 생성 채택.
@Entity
@Table(name="genres")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Genre {

    @Id @GeneratedValue(strategy= GenerationType.IDENTITY)
    @JsonProperty(value="ID", access=JsonProperty.Access.READ_ONLY)
    private Long id;

    @Column(nullable=false) @JsonProperty(value="GENRE_NM")
    private String genreNm;

}
