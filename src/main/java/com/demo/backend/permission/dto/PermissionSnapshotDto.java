package com.demo.backend.permission.dto;

import java.util.List;

public record PermissionSnapshotDto(
        List<RoleConfigDto> roles,
        String currentRoleId,
        List<CustomPageConfigDto> customPages
) {
}
