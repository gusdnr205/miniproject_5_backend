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
 * 장르 목록. 프론트(db.json)의 genre 필드 이름(ID, GENRE_NM)에 JSON 이름을 맞춘다.
 * ID는 도서의 GENRE 값과 같은 번호를 써야 하므로 자동 생성하지 않고 직접 넣는다.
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
    private Integer id;

    @Column(nullable = false, length = 50)
    @JsonProperty("GENRE_NM")
    private String genreNm;
}
