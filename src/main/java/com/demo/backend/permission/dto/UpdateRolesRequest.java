package com.demo.backend.permission.dto;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record UpdateRolesRequest(
        @NotEmpty(message = "roles 不能为空")
        List<RoleConfigDto> roles
) {
}
