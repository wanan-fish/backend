package com.demo.backend.console.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record UpdateAdminUserRequest(
        @NotBlank(message = "username 不能为空")
        @Pattern(regexp = "^[a-zA-Z0-9_]{3,64}$", message = "username 仅支持 3-64 位字母、数字和下划线")
        String username,
        @NotBlank(message = "email 不能为空")
        @Email(message = "email 格式不正确")
        String email,
        @NotBlank(message = "roleId 不能为空")
        String roleId
) {
}
