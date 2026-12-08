package com.aivle.bookapp.dto;

import java.time.Instant;
import java.util.List;

public record InsightsKeywordResponse(String month, String source, String sourceUrl,
                                      Instant fetchedAt, List<InsightsKeyword> items) {}
