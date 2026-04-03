package com.demo.backend.reader.dto;

public record ReaderDto(
        Long id,
        String name,
        String studentNo,
        String phone,
        Integer borrowLimit,
        Integer activeBorrow,
        String status
) {
}
