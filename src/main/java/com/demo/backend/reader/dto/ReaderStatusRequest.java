package com.demo.backend.reader.dto;

import jakarta.validation.constraints.NotBlank;

public record ReaderStatusRequest(
        @NotBlank(message = "状态不能为空") String status
) {
}
