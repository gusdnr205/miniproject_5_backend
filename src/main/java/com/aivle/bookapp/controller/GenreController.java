package com.aivle.bookapp.controller;

import com.aivle.bookapp.domain.Genre;
import com.aivle.bookapp.service.GenreService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * [임시 – 팀 확인 필요] FE 연동 테스트용 GET /genre (json-server 대체)
 * - FE의 목록·등록·수정·상세 화면이 장르 선택지와 이름 표시에 사용
 * - 조회만 제공 (등록·수정·삭제 없음)
 */
@RestController
@RequiredArgsConstructor
public class GenreController {
    private final GenreService genreService;

    @GetMapping("/genre")
    public List<Genre> getGenres() {
        return genreService.findAll();
    }
}
