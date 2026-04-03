package com.demo.backend.console.controller;

import com.demo.backend.common.ApiResponse;
import com.demo.backend.console.dto.AdminUserDto;
import com.demo.backend.console.dto.InventoryFlowDto;
import com.demo.backend.console.dto.OperationLogDto;
import com.demo.backend.console.dto.PublisherDto;
import com.demo.backend.console.dto.SystemSettingsDto;
import com.demo.backend.console.dto.UpdateSystemSettingsRequest;
import com.demo.backend.console.service.ConsoleDataService;
import com.demo.backend.security.RequireOperation;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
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
