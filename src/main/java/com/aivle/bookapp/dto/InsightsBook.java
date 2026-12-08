package com.aivle.bookapp.dto;

public record InsightsBook(String id, int rank, String title, String author, String publisher,
                           String isbn, String coverUrl, String url) {}
