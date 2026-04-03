package com.demo.backend.book.dto;

public record BookDto(
        Long id,
        String name,
        String isbn,
        String author,
        String category,
        Integer totalStock,
        Integer availableStock,
        String status,
        String updatedAt
) {
}
