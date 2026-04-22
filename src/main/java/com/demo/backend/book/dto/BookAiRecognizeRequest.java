package com.demo.backend.book.dto;

import jakarta.validation.constraints.NotBlank;

public record BookAiRecognizeRequest(
        @NotBlank(message = "图片地址不能为空") String imageUrl,
        String ocrTextHint
) {
}

