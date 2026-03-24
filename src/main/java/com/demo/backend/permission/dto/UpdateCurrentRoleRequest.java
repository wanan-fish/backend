package com.demo.backend.permission.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateCurrentRoleRequest(
        @NotBlank(message = "currentRoleId 不能为空")
        String currentRoleId
) {
}
