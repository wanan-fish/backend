package com.demo.backend.console.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateSystemSettingsRequest(
        @NotNull(message = "最大借阅天数不能为空")
        @Min(value = 1, message = "最大借阅天数不能小于 1")
        @Max(value = 180, message = "最大借阅天数不能大于 180")
        Integer maxBorrowDays,

        @NotNull(message = "读者借阅上限不能为空")
        @Min(value = 1, message = "读者借阅上限不能小于 1")
        @Max(value = 50, message = "读者借阅上限不能大于 50")
        Integer borrowLimit,

        @NotNull(message = "逾期罚金不能为空")
        @DecimalMin(value = "0.0", message = "逾期罚金不能小于 0")
        @DecimalMax(value = "20.0", message = "逾期罚金不能大于 20")
        Double finePerDay,

        @NotNull(message = "自动提醒开关不能为空")
        Boolean autoNotice
) {
}
