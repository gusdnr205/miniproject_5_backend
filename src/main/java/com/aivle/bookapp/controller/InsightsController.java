package com.aivle.bookapp.controller;

import com.aivle.bookapp.service.InsightsService;
import com.aivle.bookapp.dto.InsightsBookResponse;
import com.aivle.bookapp.dto.InsightsKeywordResponse;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/insights")
public class InsightsController {
    private final InsightsService service;
    public InsightsController(InsightsService service) { this.service = service; }

    @GetMapping("/bestsellers")
    public InsightsBookResponse bestsellers() { return service.bestsellers(); }

    @GetMapping("/keywords")
    public InsightsKeywordResponse keywords(@RequestParam(defaultValue = "") String month) {
        return service.keywords(month);
    }

    @GetMapping("/books")
    public InsightsBookResponse books(@RequestParam(defaultValue = "") String keyword) {
        return service.relatedBooks(keyword);
    }

}
