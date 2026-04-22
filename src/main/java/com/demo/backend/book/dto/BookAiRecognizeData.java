package com.demo.backend.book.dto;

public record BookAiRecognizeData(
        String name,
        String isbn,
        String author,
        String category,
        Integer totalStock,
        Integer availableStock,
        String status
) {
}

