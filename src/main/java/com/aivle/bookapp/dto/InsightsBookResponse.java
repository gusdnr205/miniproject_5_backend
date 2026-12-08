package com.aivle.bookapp.dto;

import java.time.Instant;
import java.util.List;

public record InsightsBookResponse(String source, String sourceUrl, Instant fetchedAt,
                                   List<InsightsBook> items) {}
