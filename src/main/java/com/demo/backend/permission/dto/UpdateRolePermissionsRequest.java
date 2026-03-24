package com.demo.backend.permission.dto;

import jakarta.validation.constraints.NotNull;
import java.util.List;

public record UpdateRolePermissionsRequest(
        @NotNull(message = "pagePermissions 不能为空")
        List<String> pagePermissions,
        @NotNull(message = "operationPermissions 不能为空")
        List<String> operationPermissions
) {
}
