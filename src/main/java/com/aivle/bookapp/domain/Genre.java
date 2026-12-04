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

/**
 * [임시 – 팀 확인 필요] FE 연동 테스트용 장르 Entity (읽기 전용)
 * - FE db.json의 genre와 같은 형식: {"ID": 1, "GENRE_NM": "소설"}
 * - ID는 Book.GENRE와 연결되는 고정 코드(1~29)라 자동 생성하지 않고 직접 지정
 */
@Entity
@Table(name = "genre")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Genre {

    @Id
    @JsonProperty("ID")
    private Long id;

    @Column(nullable = false, length = 50)
    @JsonProperty("GENRE_NM")
    private String genreNm;
}
