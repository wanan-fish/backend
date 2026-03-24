package com.demo.backend.permission.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateRoleRequest(
        @NotBlank(message = "name 不能为空")
        String name
) {
}
