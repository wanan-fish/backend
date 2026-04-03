package com.demo.backend.reader.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record ReaderSaveRequest(
        @NotBlank(message = "姓名不能为空") String name,
        @NotBlank(message = "学号不能为空") String studentNo,
        @NotBlank(message = "手机号不能为空") String phone,
        @Min(value = 0, message = "借阅上限不能小于 0") Integer borrowLimit,
        @NotBlank(message = "状态不能为空") String status
) {
}
