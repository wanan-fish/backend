package com.demo.backend.permission.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateCustomPageRequest(
        @NotBlank(message = "name 不能为空")
        String name,
        @NotBlank(message = "code 不能为空")
        String code,
        String icon,
        String description
) {
}
