package com.demo.backend.permission.dto;

import jakarta.validation.constraints.NotNull;
import java.util.List;

public record UpdateCustomPagesRequest(
        @NotNull(message = "customPages 不能为空")
        List<CustomPageConfigDto> customPages
) {
}
