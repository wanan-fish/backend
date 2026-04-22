package com.demo.backend.book.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record BookSaveRequest(
        @NotBlank(message = "书名不能为空") String name,
        String isbn,
        String coverUrl,
        String intro,
        @NotBlank(message = "作者不能为空") String author,
        @NotBlank(message = "分类不能为空") String category,
        @Min(value = 0, message = "总库存不能小于 0") Integer totalStock,
        @Min(value = 0, message = "可借库存不能小于 0") Integer availableStock,
        @NotBlank(message = "状态不能为空") String status
) {
}
