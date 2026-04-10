package com.demo.backend.console.controller;

import com.demo.backend.common.ApiResponse;
import com.demo.backend.console.dto.AdminUserDto;
import com.demo.backend.console.dto.CreateAdminUserRequest;
import com.demo.backend.console.dto.InventoryFlowDto;
import com.demo.backend.console.dto.OperationLogDto;
import com.demo.backend.console.dto.PublisherDto;
import com.demo.backend.console.dto.SystemSettingsDto;
import com.demo.backend.console.dto.UpdateAdminUserRequest;
import com.demo.backend.console.dto.UpdateAdminUserPasswordRequest;
import com.demo.backend.console.dto.UpdateSystemSettingsRequest;
import com.demo.backend.console.service.ConsoleDataService;
import com.demo.backend.security.RequireOperation;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ConsoleDataController {

    private final ConsoleDataService consoleDataService;

    public ConsoleDataController(ConsoleDataService consoleDataService) {
        this.consoleDataService = consoleDataService;
    }

    @GetMapping("/publisher/list")
    public ApiResponse<List<PublisherDto>> listPublishers(
            @RequestParam(value = "keyword", required = false) String keyword
    ) {
        return ApiResponse.success(consoleDataService.listPublishers(keyword));
    }

    @GetMapping("/admin/users")
    public ApiResponse<List<AdminUserDto>> listUsers(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "role", required = false) String role
    ) {
        return ApiResponse.success(consoleDataService.listUsers(keyword, role));
    }

    @PostMapping("/admin/users")
    @RequireOperation("用户管理")
    public ApiResponse<AdminUserDto> createUser(@Valid @RequestBody CreateAdminUserRequest request) {
        return ApiResponse.success(consoleDataService.createUser(request));
    }

    @PutMapping("/admin/users/{id}")
    @RequireOperation("用户管理")
    public ApiResponse<AdminUserDto> updateUser(
            @PathVariable("id") Long id,
            HttpSession session,
            @Valid @RequestBody UpdateAdminUserRequest request
    ) {
        Long currentUserId = extractCurrentUserId(session);
        return ApiResponse.success(consoleDataService.updateUser(id, currentUserId, request));
    }

    @PutMapping("/admin/users/{id}/password")
    @RequireOperation("用户管理")
    public ApiResponse<Boolean> resetUserPassword(
            @PathVariable("id") Long id,
            HttpSession session,
            @Valid @RequestBody UpdateAdminUserPasswordRequest request
    ) {
        Long currentUserId = extractCurrentUserId(session);
        consoleDataService.updateUserPassword(id, currentUserId, request);
        return ApiResponse.success(true);
    }

    private Long extractCurrentUserId(HttpSession session) {
        Object value = session.getAttribute("AUTH_USER_ID");
        if (value instanceof Long userId) {
            return userId;
        }
        return null;
    }

    @GetMapping("/admin/logs")
    public ApiResponse<List<OperationLogDto>> listOperationLogs(
            @RequestParam(value = "keyword", required = false) String keyword
    ) {
        return ApiResponse.success(consoleDataService.listOperationLogs(keyword));
    }

    @GetMapping("/inventory/flows")
    public ApiResponse<List<InventoryFlowDto>> listInventoryFlows(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "type", required = false) String type
    ) {
        return ApiResponse.success(consoleDataService.listInventoryFlows(keyword, type));
    }

    @GetMapping("/system/settings")
    public ApiResponse<SystemSettingsDto> getSystemSettings() {
        return ApiResponse.success(consoleDataService.getSystemSettings());
    }

    @PutMapping("/system/settings")
    @RequireOperation("系统参数修改")
    public ApiResponse<SystemSettingsDto> updateSystemSettings(@Valid @RequestBody UpdateSystemSettingsRequest request) {
        return ApiResponse.success(consoleDataService.updateSystemSettings(request));
    }
}
