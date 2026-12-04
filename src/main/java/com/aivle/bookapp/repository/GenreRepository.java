package com.aivle.bookapp.repository;

import com.aivle.bookapp.domain.Genre;
import org.springframework.data.jpa.repository.JpaRepository;

/** [임시 – 팀 확인 필요] FE 연동 테스트용 */
public interface GenreRepository extends JpaRepository<Genre, Long> {
}
