package com.demo.backend.book.dto;

import jakarta.validation.constraints.NotBlank;

public record BookStatusRequest(
        @NotBlank(message = "状态不能为空") String status
) {
}
