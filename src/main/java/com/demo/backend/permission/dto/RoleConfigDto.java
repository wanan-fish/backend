package com.demo.backend.permission.dto;

import java.util.List;

public record RoleConfigDto(
        String id,
        String name,
        Boolean builtin,
        List<String> pagePermissions,
        List<String> operationPermissions
) {
}
