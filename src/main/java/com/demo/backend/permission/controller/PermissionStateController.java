package com.demo.backend.permission.controller;

import com.demo.backend.common.ApiResponse;
import com.demo.backend.permission.dto.CreateCustomPageRequest;
import com.demo.backend.permission.dto.CreateRoleRequest;
import com.demo.backend.permission.dto.CustomPageConfigDto;
import com.demo.backend.permission.dto.PermissionSnapshotDto;
import com.demo.backend.permission.dto.RoleConfigDto;
import com.demo.backend.permission.dto.UpdateCustomPageRequest;
import com.demo.backend.permission.dto.UpdateCustomPageStatusRequest;
import com.demo.backend.permission.dto.UpdateCurrentRoleRequest;
import com.demo.backend.permission.dto.UpdateCustomPagesRequest;
import com.demo.backend.permission.dto.UpdateRolePermissionsRequest;
import com.demo.backend.permission.dto.UpdateRolesRequest;
import com.demo.backend.permission.service.PermissionStateService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/permission")
public class PermissionStateController {

    private final PermissionStateService permissionStateService;

    public PermissionStateController(PermissionStateService permissionStateService) {
        this.permissionStateService = permissionStateService;
    }

    @GetMapping("/snapshot")
    public ApiResponse<PermissionSnapshotDto> getSnapshot() {
        return ApiResponse.success(permissionStateService.snapshot());
    }

    @GetMapping("/roles")
    public ApiResponse<List<RoleConfigDto>> getRoles() {
        return ApiResponse.success(permissionStateService.listRoles());
    }

    @PostMapping("/roles")
    public ApiResponse<RoleConfigDto> createRole(@Valid @RequestBody CreateRoleRequest request) {
        return ApiResponse.success(permissionStateService.createRole(request));
    }

    @DeleteMapping("/roles/{id}")
    public ApiResponse<Boolean> deleteRole(@PathVariable("id") String id) {
        permissionStateService.deleteRole(id);
        return ApiResponse.success(true);
    }

    @PutMapping("/roles/{id}/permissions")
    public ApiResponse<Boolean> updateRolePermissions(
            @PathVariable("id") String id,
            @Valid @RequestBody UpdateRolePermissionsRequest request
    ) {
        permissionStateService.updateRolePermissions(id, request);
        return ApiResponse.success(true);
    }

    @PutMapping("/roles")
    public ApiResponse<Boolean> updateRoles(@Valid @RequestBody UpdateRolesRequest request) {
        permissionStateService.updateRoles(request.roles());
        return ApiResponse.success(true);
    }

    @PutMapping("/current-role")
    public ApiResponse<Boolean> updateCurrentRole(@Valid @RequestBody UpdateCurrentRoleRequest request) {
        permissionStateService.updateCurrentRole(request.currentRoleId());
        return ApiResponse.success(true);
    }

    @GetMapping("/custom-pages")
    public ApiResponse<List<CustomPageConfigDto>> getCustomPages() {
        return ApiResponse.success(permissionStateService.listCustomPages());
    }

    @PostMapping("/custom-pages")
    public ApiResponse<CustomPageConfigDto> createCustomPage(@Valid @RequestBody CreateCustomPageRequest request) {
        return ApiResponse.success(permissionStateService.createCustomPage(request));
    }

    @PutMapping("/custom-pages/{id}")
    public ApiResponse<Boolean> updateCustomPage(
            @PathVariable("id") String id,
            @Valid @RequestBody UpdateCustomPageRequest request
    ) {
        permissionStateService.updateCustomPage(id, request);
        return ApiResponse.success(true);
    }

    @PutMapping("/custom-pages/{id}/status")
    public ApiResponse<Boolean> updateCustomPageStatus(
            @PathVariable("id") String id,
            @Valid @RequestBody UpdateCustomPageStatusRequest request
    ) {
        permissionStateService.updateCustomPageStatus(id, request.status());
        return ApiResponse.success(true);
    }

    @DeleteMapping("/custom-pages/{id}")
    public ApiResponse<Boolean> deleteCustomPage(@PathVariable("id") String id) {
        permissionStateService.deleteCustomPage(id);
        return ApiResponse.success(true);
    }

    @PutMapping("/custom-pages")
    public ApiResponse<Boolean> updateCustomPages(@Valid @RequestBody UpdateCustomPagesRequest request) {
        permissionStateService.updateCustomPages(request.customPages());
        return ApiResponse.success(true);
    }
}
