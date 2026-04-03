package com.demo.backend.borrow.dto;

import jakarta.validation.constraints.NotBlank;

public record BorrowCreateRequest(
        @NotBlank(message = "读者不能为空") String reader,
        @NotBlank(message = "图书不能为空") String book,
        @NotBlank(message = "借出日期不能为空") String borrowAt,
        @NotBlank(message = "应还日期不能为空") String dueAt
) {
}
