package com.aivle.bookapp.service;

import com.aivle.bookapp.domain.Genre;
import com.aivle.bookapp.repository.GenreRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** [임시 – 팀 확인 필요] FE 연동 테스트용 장르 조회 (읽기 전용) */
@Service
@RequiredArgsConstructor
public class GenreService {
    private final GenreRepository genreRepository;

    /** 장르 전체 (ID 순) */
    @Transactional(readOnly = true)
    public List<Genre> findAll() {
        return genreRepository.findAll(Sort.by("id"));
    }
}
