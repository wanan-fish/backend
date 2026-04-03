package com.demo.backend.borrow.dto;

public record BorrowDto(
        Long id,
        String reader,
        String book,
        String borrowAt,
        String dueAt,
        String returnAt,
        Integer overdueDays,
        String status
) {
}
