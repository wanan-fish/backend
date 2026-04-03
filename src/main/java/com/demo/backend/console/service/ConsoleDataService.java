package com.demo.backend.console.service;

import com.demo.backend.auth.persistence.UserAccountEntity;
import com.demo.backend.auth.repository.UserAccountRepository;
import com.demo.backend.console.dto.AdminUserDto;
import com.demo.backend.console.dto.InventoryFlowDto;
import com.demo.backend.console.dto.OperationLogDto;
import com.demo.backend.console.dto.PublisherDto;
import com.demo.backend.console.dto.SystemSettingsDto;
import com.demo.backend.console.dto.UpdateSystemSettingsRequest;
import com.demo.backend.permission.persistence.PermissionKvEntity;
import com.demo.backend.permission.repository.PermissionKvRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;

@Service
public class ConsoleDataService {

    private static final String KEY_PUBLISHERS = "console.publishers";
    private static final String KEY_OPERATION_LOGS = "console.operationLogs";
    private static final String KEY_INVENTORY_FLOWS = "console.inventoryFlows";
    private static final String KEY_SYSTEM_SETTINGS = "console.systemSettings";

    private static final DateTimeFormatter DATETIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final UserAccountRepository userAccountRepository;
    private final PermissionKvRepository permissionKvRepository;
    private final ObjectMapper objectMapper;

    public ConsoleDataService(
            UserAccountRepository userAccountRepository,
            PermissionKvRepository permissionKvRepository,
            ObjectMapper objectMapper
    ) {
        this.userAccountRepository = userAccountRepository;
        this.permissionKvRepository = permissionKvRepository;
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void initDefaults() {
        if (permissionKvRepository.findByBizKey(KEY_PUBLISHERS).isEmpty()) {
            writeJson(KEY_PUBLISHERS, new ArrayList<PublisherDto>());
        }

        if (permissionKvRepository.findByBizKey(KEY_OPERATION_LOGS).isEmpty()) {
            writeJson(KEY_OPERATION_LOGS, new ArrayList<OperationLogDto>());
        }

        if (permissionKvRepository.findByBizKey(KEY_INVENTORY_FLOWS).isEmpty()) {
            writeJson(KEY_INVENTORY_FLOWS, new ArrayList<InventoryFlowDto>());
        }

        if (permissionKvRepository.findByBizKey(KEY_SYSTEM_SETTINGS).isEmpty()) {
            writeJson(KEY_SYSTEM_SETTINGS, new SystemSettingsDto(30, 10, 1.0, true));
        }
    }

    public List<AdminUserDto> listUsers(String keyword, String role) {
        String normalizedKeyword = normalize(keyword);
        String normalizedRole = normalize(role);

        return userAccountRepository.findAll().stream()
                .map(this::mapUser)
                .filter(user -> {
                    if (normalizedKeyword.isBlank()) {
                        return true;
                    }
                    return containsIgnoreCase(user.username(), normalizedKeyword)
                            || containsIgnoreCase(user.phone(), normalizedKeyword);
                })
                .filter(user -> normalizedRole.isBlank() || normalizedRole.equals(user.role()))
                .toList();
    }

    public List<PublisherDto> listPublishers(String keyword) {
        String normalizedKeyword = normalize(keyword);
        return loadPublishers().stream()
                .filter(item -> normalizedKeyword.isBlank() || containsIgnoreCase(item.name(), normalizedKeyword))
                .toList();
    }

    public List<OperationLogDto> listOperationLogs(String keyword) {
        String normalizedKeyword = normalize(keyword);
        return loadOperationLogs().stream()
                .filter(item -> {
                    if (normalizedKeyword.isBlank()) {
                        return true;
                    }
                    return containsIgnoreCase(item.operator(), normalizedKeyword)
                            || containsIgnoreCase(item.action(), normalizedKeyword);
                })
                .toList();
    }

    public List<InventoryFlowDto> listInventoryFlows(String keyword, String type) {
        String normalizedKeyword = normalize(keyword);
        String normalizedType = normalize(type);

        return loadInventoryFlows().stream()
                .filter(item -> normalizedKeyword.isBlank() || containsIgnoreCase(item.book(), normalizedKeyword))
                .filter(item -> normalizedType.isBlank() || normalizedType.equals(item.type()))
                .toList();
    }

    public SystemSettingsDto getSystemSettings() {
        return readJson(
                KEY_SYSTEM_SETTINGS,
                objectMapper.getTypeFactory().constructType(SystemSettingsDto.class),
                new SystemSettingsDto(30, 10, 1.0, true)
        );
    }

    public SystemSettingsDto updateSystemSettings(UpdateSystemSettingsRequest request) {
        SystemSettingsDto settings = new SystemSettingsDto(
                request.maxBorrowDays(),
                request.borrowLimit(),
                request.finePerDay(),
                request.autoNotice()
        );
        writeJson(KEY_SYSTEM_SETTINGS, settings);
        return settings;
    }

    private AdminUserDto mapUser(UserAccountEntity entity) {
        String username = entity.getUsername();
        String role = "admin".equalsIgnoreCase(username) ? "超级管理员" : "图书管理员";
        String name = "admin".equalsIgnoreCase(username) ? "系统管理员" : username;
        String phone = buildPhoneFromUserId(entity.getId());
        String loginAt = formatDatetime(entity.getCreatedAt());

        return new AdminUserDto(
                entity.getId(),
                username,
                name,
                phone,
                role,
                "启用",
                loginAt
        );
    }

    private List<PublisherDto> loadPublishers() {
        JavaType type = objectMapper.getTypeFactory().constructCollectionType(List.class, PublisherDto.class);
        return readJson(KEY_PUBLISHERS, type, new ArrayList<>());
    }

    private List<OperationLogDto> loadOperationLogs() {
        JavaType type = objectMapper.getTypeFactory().constructCollectionType(List.class, OperationLogDto.class);
        return readJson(KEY_OPERATION_LOGS, type, new ArrayList<>());
    }

    private List<InventoryFlowDto> loadInventoryFlows() {
        JavaType type = objectMapper.getTypeFactory().constructCollectionType(List.class, InventoryFlowDto.class);
        return readJson(KEY_INVENTORY_FLOWS, type, new ArrayList<>());
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    private boolean containsIgnoreCase(String source, String keyword) {
        if (source == null || keyword == null) {
            return false;
        }
        return source.toLowerCase(Locale.ROOT).contains(keyword.toLowerCase(Locale.ROOT));
    }

    private String formatDatetime(LocalDateTime value) {
        LocalDateTime datetime = value == null ? LocalDateTime.now() : value;
        return datetime.format(DATETIME_FORMATTER);
    }

    private String buildPhoneFromUserId(Long userId) {
        long safeId = userId == null ? 0L : userId;
        return "139" + String.format("%08d", safeId % 100_000_000);
    }

    private <T> T readJson(String key, JavaType type, T fallback) {
        return permissionKvRepository.findByBizKey(key)
                .map(PermissionKvEntity::getBizValue)
                .map(value -> {
                    try {
                        return objectMapper.readValue(value, type);
                    } catch (JsonProcessingException e) {
                        return fallback;
                    }
                })
                .orElse(fallback);
    }

    private void writeJson(String key, Object value) {
        try {
            writeText(key, objectMapper.writeValueAsString(value));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("JSON 序列化失败", e);
        }
    }

    private void writeText(String key, String value) {
        PermissionKvEntity entity = permissionKvRepository.findByBizKey(key).orElseGet(PermissionKvEntity::new);
        entity.setBizKey(key);
        entity.setBizValue(value);
        permissionKvRepository.save(entity);
    }
}
