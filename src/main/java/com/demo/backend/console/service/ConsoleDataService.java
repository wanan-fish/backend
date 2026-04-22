package com.demo.backend.console.service;

import com.demo.backend.auth.persistence.UserAccountEntity;
import com.demo.backend.auth.repository.UserAccountRepository;
import com.demo.backend.auth.service.PasswordHashService;
import com.demo.backend.common.ForbiddenException;
import com.demo.backend.console.dto.AdminUserDto;
import com.demo.backend.console.dto.CreateAdminUserRequest;
import com.demo.backend.console.dto.InventoryFlowDto;
import com.demo.backend.console.dto.OperationLogDto;
import com.demo.backend.console.dto.PublisherDto;
import com.demo.backend.console.dto.SystemSettingsDto;
import com.demo.backend.console.dto.UpdateAdminUserRequest;
import com.demo.backend.console.dto.UpdateAdminUserPasswordRequest;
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
    private final PasswordHashService passwordHashService;
    private final PermissionKvRepository permissionKvRepository;
    private final ObjectMapper objectMapper;

    public ConsoleDataService(
            UserAccountRepository userAccountRepository,
            PasswordHashService passwordHashService,
            PermissionKvRepository permissionKvRepository,
            ObjectMapper objectMapper
    ) {
        this.userAccountRepository = userAccountRepository;
        this.passwordHashService = passwordHashService;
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
                            || containsIgnoreCase(user.email(), normalizedKeyword);
                })
                .filter(user -> normalizedRole.isBlank() || normalizedRole.equals(user.role()))
                .toList();
    }

    public AdminUserDto updateUser(Long id, Long currentUserId, UpdateAdminUserRequest request) {
        UserAccountEntity entity = userAccountRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("用户不存在"));

        validateCanModifySuperAdmin(entity, currentUserId);

        String username = request.username().trim();
        String email = request.email().trim();
        String roleId = normalizeRoleId(request.roleId());

        if (userAccountRepository.existsByUsernameAndIdNot(username, id)) {
            throw new IllegalArgumentException("用户名已存在");
        }
        if (userAccountRepository.existsByEmailAndIdNot(email, id)) {
            throw new IllegalArgumentException("邮箱已存在");
        }

        entity.setUsername(username);
        entity.setEmail(email);
        entity.setRoleId(roleId);

        UserAccountEntity saved = userAccountRepository.save(entity);
        return mapUser(saved);
    }

    public AdminUserDto createUser(CreateAdminUserRequest request) {
        String username = request.username().trim();
        String email = request.email().trim();
        String roleId = normalizeRoleId(request.roleId());

        if (userAccountRepository.existsByUsername(username)) {
            throw new IllegalArgumentException("用户名已存在");
        }
        if (userAccountRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("邮箱已存在");
        }

        UserAccountEntity entity = new UserAccountEntity();
        entity.setUsername(username);
        entity.setEmail(email);
        entity.setRoleId(roleId);
        entity.setPasswordHash(passwordHashService.hash(request.password()));

        UserAccountEntity saved = userAccountRepository.save(entity);
        return mapUser(saved);
    }

    public void updateUserPassword(Long id, Long currentUserId, UpdateAdminUserPasswordRequest request) {
        UserAccountEntity entity = userAccountRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("用户不存在"));
        validateCanModifySuperAdmin(entity, currentUserId);
        entity.setPasswordHash(passwordHashService.hash(request.password()));
        userAccountRepository.save(entity);
    }

    private void validateCanModifySuperAdmin(UserAccountEntity targetUser, Long currentUserId) {
        String roleId = normalizeRoleId(targetUser.getRoleId());
        if (!"admin".equals(roleId)) {
            return;
        }
        if (currentUserId == null || !targetUser.getId().equals(currentUserId)) {
            throw new ForbiddenException("超级管理员仅允许本人修改");
        }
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

    public synchronized void appendOperationLog(String operator, String module, String action, String ip) {
        List<OperationLogDto> logs = new ArrayList<>(loadOperationLogs());
        logs.add(new OperationLogDto(
                normalizeOrDefault(operator, "系统"),
                normalizeOrDefault(module, "图书管理"),
                normalizeOrDefault(action, "操作"),
                normalizeOrDefault(ip, "-"),
                formatDatetime(LocalDateTime.now())
        ));
        writeJson(KEY_OPERATION_LOGS, logs);
    }

    public synchronized void appendInventoryFlow(String book, String type, Integer count, String operator) {
        List<InventoryFlowDto> flows = new ArrayList<>(loadInventoryFlows());
        flows.add(new InventoryFlowDto(
                String.valueOf(System.currentTimeMillis()),
                normalizeOrDefault(book, "-"),
                normalizeOrDefault(type, "入库"),
                count == null ? 0 : count,
                normalizeOrDefault(operator, "系统"),
                formatDatetime(LocalDateTime.now())
        ));
        writeJson(KEY_INVENTORY_FLOWS, flows);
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
        String roleId = normalizeRoleId(entity.getRoleId());
        String role = resolveRoleName(roleId);
        String name = username;
        String loginAt = formatDatetime(entity.getCreatedAt());

        return new AdminUserDto(
                entity.getId(),
                username,
                name,
            entity.getEmail(),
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

    private String normalizeOrDefault(String value, String fallback) {
        String normalized = normalize(value);
        return normalized.isBlank() ? fallback : normalized;
    }

    private String normalizeRoleId(String roleId) {
        if (roleId == null) {
            return "book";
        }
        String normalized = roleId.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "admin", "book", "audit" -> normalized;
            default -> "book";
        };
    }

    private String resolveRoleName(String roleId) {
        return switch (roleId) {
            case "admin" -> "超级管理员";
            case "audit" -> "审计员";
            default -> "图书管理员";
        };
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
