package com.aivle.bookapp.controller;

import com.aivle.bookapp.domain.Genre;
import com.aivle.bookapp.service.GenreService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class GenreController {
    private final GenreService genreService;

    @GetMapping("/genre")
    public List<Genre> getGenre() {return genreService.findAll();}

}
