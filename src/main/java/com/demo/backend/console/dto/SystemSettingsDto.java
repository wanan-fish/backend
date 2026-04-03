package com.demo.backend.console.dto;

public record SystemSettingsDto(
        Integer maxBorrowDays,
        Integer borrowLimit,
        Double finePerDay,
        Boolean autoNotice
) {
}
