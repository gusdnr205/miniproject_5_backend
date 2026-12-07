package com.aivle.bookapp.repository;

import com.aivle.bookapp.domain.Genre;
import org.springframework.data.jpa.repository.JpaRepository;

// [원본 연결 조정 / 사용자 선택 4A]
// 이은주 Genre.id(Integer)를 유지하므로 정서윤 Repository의 ID 타입만 맞춘다.
public interface GenreRepository extends JpaRepository<Genre, Integer> { }