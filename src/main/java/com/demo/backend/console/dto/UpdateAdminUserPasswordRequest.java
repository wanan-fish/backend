package com.demo.backend.console.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateAdminUserPasswordRequest(
        @NotBlank(message = "password 不能为空")
        @Size(min = 6, max = 64, message = "password 长度需在 6-64 之间")
        String password
) {
}
