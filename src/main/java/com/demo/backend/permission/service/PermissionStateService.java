package com.demo.backend.permission.service;

import com.demo.backend.auth.persistence.UserAccountEntity;
import com.demo.backend.auth.repository.UserAccountRepository;
import com.demo.backend.permission.dto.CreateCustomPageRequest;
import com.demo.backend.permission.dto.CreateRoleRequest;
import com.demo.backend.permission.dto.CustomPageConfigDto;
import com.demo.backend.permission.dto.PermissionSnapshotDto;
import com.demo.backend.permission.dto.RoleConfigDto;
import com.demo.backend.permission.dto.UpdateCustomPageRequest;
import com.demo.backend.permission.dto.UpdateRolePermissionsRequest;
import com.demo.backend.permission.persistence.PermissionKvEntity;
import com.demo.backend.permission.repository.PermissionKvRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Service
public class PermissionStateService {

    private static final String KEY_ROLES = "roles";
    private static final String DEFAULT_ROLE_ID = "admin";
    private static final String KEY_CUSTOM_PAGES = "customPages";
    private static final String SESSION_CURRENT_ROLE = "CURRENT_ROLE_ID";
    private static final String SESSION_AUTH_USER_ID = "AUTH_USER_ID";

    private final PermissionKvRepository kvRepository;
    private final UserAccountRepository userAccountRepository;
    private final ObjectMapper objectMapper;

    public PermissionStateService(
            PermissionKvRepository kvRepository,
            UserAccountRepository userAccountRepository,
            ObjectMapper objectMapper
    ) {
        this.kvRepository = kvRepository;
        this.userAccountRepository = userAccountRepository;
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void initDefaults() {
        if (kvRepository.findByBizKey(KEY_ROLES).isPresent()) {
            return;
        }

        List<RoleConfigDto> defaultRoles = new ArrayList<>();
        defaultRoles.add(
                new RoleConfigDto(
                        "admin",
                        "超级管理员",
                        true,
                        List.of(
                                "/dashboard",
                                "/books/list",
                                "/books/category",
                                "/books/author",
                                "/books/publisher",
                                "/readers/list",
                                "/borrow/records",
                                "/borrow/overdue",
                                "/inventory/flow",
                                "/admin/users",
                                "/admin/roles",
                                "/admin/pages",
                                "/admin/logs",
                                "/admin/settings"
                        ),
                        List.of(
                                "图书新增",
                                "图书删除",
                                "读者新增",
                                "读者编辑",
                                "读者删除",
                                "借书登记",
                                "还书登记",
                                "续借处理",
                                "角色管理",
                                "权限配置",
                                "系统参数修改"
                        )
                )
        );
                defaultRoles.add(
                new RoleConfigDto(
                        "book",
                        "图书管理员",
                        false,
                        List.of(
                                "/dashboard",
                                "/books/list",
                                "/books/category",
                                "/books/author",
                                "/books/publisher",
                                "/readers/list",
                                "/borrow/records",
                                "/borrow/overdue",
                                "/inventory/flow"
                        ),
                        List.of("图书新增", "图书编辑", "读者新增", "读者编辑", "借书登记", "还书登记", "续借处理")
                )
        );

        saveRoles(defaultRoles);
        saveCustomPages(new ArrayList<>());
    }

    public synchronized PermissionSnapshotDto snapshot() {
        List<RoleConfigDto> roles = loadRoles();
        return new PermissionSnapshotDto(roles, resolveCurrentRoleId(roles), loadCustomPages());
    }

    public synchronized List<RoleConfigDto> listRoles() {
        return loadRoles();
    }

    public synchronized RoleConfigDto createRole(CreateRoleRequest request) {
        List<RoleConfigDto> roles = loadRoles();
        String roleName = request.name().trim();
        boolean exists = roles.stream().anyMatch(item -> item.name().equals(roleName));
        if (exists) {
            throw new IllegalArgumentException("角色名称已存在");
        }

        RoleConfigDto role = new RoleConfigDto(
                "role_" + System.currentTimeMillis(),
                roleName,
                false,
                List.of("/dashboard"),
                List.of()
        );

        roles.add(role);
        saveRoles(roles);
        return role;
    }

    public synchronized void deleteRole(String roleId) {
        List<RoleConfigDto> roles = loadRoles();
        RoleConfigDto target = roles.stream().filter(item -> item.id().equals(roleId)).findFirst().orElse(null);
        if (target == null) {
            return;
        }
        if (Boolean.TRUE.equals(target.builtin())) {
            throw new IllegalArgumentException("内置角色不允许删除");
        }

        roles.removeIf(item -> item.id().equals(roleId));
        saveRoles(roles);

        String sessionRoleId = readSessionCurrentRoleId();
        if (Objects.equals(sessionRoleId, roleId) && !roles.isEmpty()) {
            setSessionCurrentRoleId(roles.get(0).id());
        }
    }

    public synchronized void updateRolePermissions(String roleId, UpdateRolePermissionsRequest request) {
        List<RoleConfigDto> roles = loadRoles();
        int index = findRoleIndex(roles, roleId);
        if (index < 0) {
            return;
        }

        RoleConfigDto current = roles.get(index);
        roles.set(
                index,
                new RoleConfigDto(
                        current.id(),
                        current.name(),
                        current.builtin(),
                        deduplicate(request.pagePermissions()),
                        deduplicate(request.operationPermissions())
                )
        );
        saveRoles(roles);
    }

    public synchronized List<CustomPageConfigDto> listCustomPages() {
        List<CustomPageConfigDto> pages = loadCustomPages();
        pages.sort(Comparator.comparing(CustomPageConfigDto::updatedAt).reversed());
        return pages;
    }

    public synchronized CustomPageConfigDto createCustomPage(CreateCustomPageRequest request) {
        List<CustomPageConfigDto> pages = loadCustomPages();
        String normalizedCode = normalizeCode(request.code());
        boolean exists = pages.stream().anyMatch(item -> item.code().equals(normalizedCode));
        if (exists) {
            throw new IllegalArgumentException("页面编码已存在");
        }

        String now = String.valueOf(System.currentTimeMillis());
        CustomPageConfigDto page = new CustomPageConfigDto(
                "page_" + now,
                request.name().trim(),
                normalizedCode,
                request.icon() == null || request.icon().isBlank() ? "Document" : request.icon(),
                1,
                request.description() == null ? "" : request.description().trim(),
                now,
                now
        );

        pages.add(page);
        saveCustomPages(pages);
        grantAdminPagePath(buildCustomPath(normalizedCode));
        return page;
    }

    public synchronized void updateCustomPage(String id, UpdateCustomPageRequest request) {
        List<CustomPageConfigDto> pages = loadCustomPages();
        int index = findPageIndex(pages, id);
        if (index < 0) {
            return;
        }

        CustomPageConfigDto oldPage = pages.get(index);
        String nextCode = normalizeCode(request.code());
        boolean duplicated = pages.stream().anyMatch(item -> !item.id().equals(id) && item.code().equals(nextCode));
        if (duplicated) {
            throw new IllegalArgumentException("页面编码已存在");
        }

        String now = String.valueOf(System.currentTimeMillis());
        CustomPageConfigDto nextPage = new CustomPageConfigDto(
                oldPage.id(),
                request.name().trim(),
                nextCode,
                request.icon() == null || request.icon().isBlank() ? "Document" : request.icon(),
                oldPage.status(),
                request.description() == null ? "" : request.description().trim(),
                oldPage.createdAt(),
                now
        );

        pages.set(index, nextPage);
        saveCustomPages(pages);

        String oldPath = buildCustomPath(oldPage.code());
        String newPath = buildCustomPath(nextCode);
        if (!Objects.equals(oldPath, newPath)) {
            replaceRolePagePath(oldPath, newPath);
        }
    }

    public synchronized void updateCustomPageStatus(String id, Integer status) {
        List<CustomPageConfigDto> pages = loadCustomPages();
        int index = findPageIndex(pages, id);
        if (index < 0) {
            return;
        }

        CustomPageConfigDto current = pages.get(index);
        pages.set(
                index,
                new CustomPageConfigDto(
                        current.id(),
                        current.name(),
                        current.code(),
                        current.icon(),
                        status,
                        current.description(),
                        current.createdAt(),
                        String.valueOf(System.currentTimeMillis())
                )
        );
        saveCustomPages(pages);
    }

    public synchronized void deleteCustomPage(String id) {
        List<CustomPageConfigDto> pages = loadCustomPages();
        CustomPageConfigDto target = pages.stream().filter(item -> item.id().equals(id)).findFirst().orElse(null);
        if (target == null) {
            return;
        }

        pages.removeIf(item -> item.id().equals(id));
        saveCustomPages(pages);
        removeRolePagePath(buildCustomPath(target.code()));
    }

    public synchronized void updateRoles(List<RoleConfigDto> nextRoles) {
        saveRoles(nextRoles);
        List<RoleConfigDto> roles = loadRoles();

        String sessionRoleId = readSessionCurrentRoleId();
        boolean sessionRoleExists = roles.stream().anyMatch(role -> role.id().equals(sessionRoleId));
        if (!sessionRoleExists && !roles.isEmpty()) {
            setSessionCurrentRoleId(roles.get(0).id());
        }
    }

    public synchronized void updateCurrentRole(String nextCurrentRoleId) {
        List<RoleConfigDto> roles = loadRoles();
        boolean roleExists = roles.stream().anyMatch(role -> role.id().equals(nextCurrentRoleId));
        if (roleExists) {
            setSessionCurrentRoleId(nextCurrentRoleId);
        }
    }

    public synchronized void updateCustomPages(List<CustomPageConfigDto> nextCustomPages) {
        saveCustomPages(nextCustomPages);
    }

    public synchronized boolean hasOperationPermission(String operationCode) {
        if (operationCode == null || operationCode.isBlank()) {
            return true;
        }

        List<RoleConfigDto> roles = loadRoles();
        String currentRoleId = resolveCurrentRoleId(roles);
        return roles.stream()
                .filter(role -> role.id().equals(currentRoleId))
                .findFirst()
                .map(role -> {
                    if ("admin".equals(role.id())) {
                        return true;
                    }
                    return role.operationPermissions() != null && role.operationPermissions().contains(operationCode);
                })
                .orElse(false);
    }

    private String resolveCurrentRoleId(List<RoleConfigDto> roles) {
        String userPrimaryRoleId = resolveCurrentUserPrimaryRoleId();
        if (userPrimaryRoleId != null && roles.stream().anyMatch(role -> role.id().equals(userPrimaryRoleId))) {
            return userPrimaryRoleId;
        }

        String sessionRoleId = readSessionCurrentRoleId();
        if (sessionRoleId != null && roles.stream().anyMatch(role -> role.id().equals(sessionRoleId))) {
            return sessionRoleId;
        }

        if (!roles.isEmpty()) {
            return roles.get(0).id();
        }
        return DEFAULT_ROLE_ID;
    }

    private String resolveCurrentUserPrimaryRoleId() {
        Long userId = readSessionUserId();
        if (userId == null) {
            return null;
        }
        return userAccountRepository.findById(userId)
                .map(UserAccountEntity::getRoleId)
                .filter(roleId -> roleId != null && !roleId.isBlank())
                .orElse(DEFAULT_ROLE_ID);
    }

    private Long readSessionUserId() {
        HttpSession session = getCurrentSession(false);
        if (session == null) {
            return null;
        }
        Object value = session.getAttribute(SESSION_AUTH_USER_ID);
        if (value instanceof Long userId) {
            return userId;
        }
        return null;
    }

    private String readSessionCurrentRoleId() {
        HttpSession session = getCurrentSession(false);
        if (session == null) {
            return null;
        }
        Object value = session.getAttribute(SESSION_CURRENT_ROLE);
        if (value instanceof String roleId && !roleId.isBlank()) {
            return roleId;
        }
        return null;
    }

    private boolean setSessionCurrentRoleId(String roleId) {
        HttpSession session = getCurrentSession(true);
        if (session == null) {
            return false;
        }
        session.setAttribute(SESSION_CURRENT_ROLE, roleId);
        return true;
    }

    private HttpSession getCurrentSession(boolean createIfAbsent) {
        var requestAttributes = RequestContextHolder.getRequestAttributes();
        if (!(requestAttributes instanceof ServletRequestAttributes servletAttributes)) {
            return null;
        }
        HttpServletRequest request = servletAttributes.getRequest();
        return request == null ? null : request.getSession(createIfAbsent);
    }

    private int findRoleIndex(List<RoleConfigDto> roles, String roleId) {
        for (int i = 0; i < roles.size(); i++) {
            if (roles.get(i).id().equals(roleId)) {
                return i;
            }
        }
        return -1;
    }

    private int findPageIndex(List<CustomPageConfigDto> pages, String id) {
        for (int i = 0; i < pages.size(); i++) {
            if (pages.get(i).id().equals(id)) {
                return i;
            }
        }
        return -1;
    }

    private void grantAdminPagePath(String path) {
        List<RoleConfigDto> roles = loadRoles();
        int adminIndex = findRoleIndex(roles, "admin");
        if (adminIndex < 0) {
            return;
        }

        RoleConfigDto admin = roles.get(adminIndex);
        if (admin.pagePermissions().contains(path)) {
            return;
        }

        List<String> nextPages = new ArrayList<>(admin.pagePermissions());
        nextPages.add(path);
        roles.set(
                adminIndex,
                new RoleConfigDto(admin.id(), admin.name(), admin.builtin(), deduplicate(nextPages), admin.operationPermissions())
        );
        saveRoles(roles);
    }

    private void replaceRolePagePath(String oldPath, String newPath) {
        List<RoleConfigDto> roles = loadRoles();
        for (int i = 0; i < roles.size(); i++) {
            RoleConfigDto role = roles.get(i);
            List<String> replaced = role.pagePermissions().stream().map(path -> path.equals(oldPath) ? newPath : path).toList();
            roles.set(i, new RoleConfigDto(role.id(), role.name(), role.builtin(), deduplicate(replaced), role.operationPermissions()));
        }
        saveRoles(roles);
    }

    private void removeRolePagePath(String path) {
        List<RoleConfigDto> roles = loadRoles();
        for (int i = 0; i < roles.size(); i++) {
            RoleConfigDto role = roles.get(i);
            List<String> filtered = role.pagePermissions().stream().filter(item -> !item.equals(path)).toList();
            roles.set(i, new RoleConfigDto(role.id(), role.name(), role.builtin(), filtered, role.operationPermissions()));
        }
        saveRoles(roles);
    }

    private List<String> deduplicate(List<String> source) {
        return source == null ? List.of() : source.stream().filter(Objects::nonNull).distinct().toList();
    }

    private String normalizeCode(String code) {
        return code == null ? "" : code.trim().toLowerCase();
    }

    private String buildCustomPath(String code) {
        return "/custom/" + code;
    }

    private List<RoleConfigDto> loadRoles() {
        JavaType type = objectMapper.getTypeFactory().constructCollectionType(List.class, RoleConfigDto.class);
        return readJson(KEY_ROLES, type, new ArrayList<>());
    }

    private List<CustomPageConfigDto> loadCustomPages() {
        JavaType type = objectMapper.getTypeFactory().constructCollectionType(List.class, CustomPageConfigDto.class);
        return readJson(KEY_CUSTOM_PAGES, type, new ArrayList<>());
    }

    private void saveRoles(List<RoleConfigDto> roles) {
        writeJson(KEY_ROLES, roles);
    }

    private void saveCustomPages(List<CustomPageConfigDto> pages) {
        writeJson(KEY_CUSTOM_PAGES, pages);
    }

    private <T> T readJson(String key, JavaType type, T fallback) {
        return kvRepository.findByBizKey(key)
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

    private String readText(String key, String fallback) {
        return kvRepository.findByBizKey(key).map(PermissionKvEntity::getBizValue).orElse(fallback);
    }

    private void writeJson(String key, Object value) {
        try {
            writeText(key, objectMapper.writeValueAsString(value));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("JSON 序列化失败", e);
        }
    }

    private void writeText(String key, String value) {
        PermissionKvEntity entity = kvRepository.findByBizKey(key).orElseGet(PermissionKvEntity::new);
        entity.setBizKey(key);
        entity.setBizValue(value);
        kvRepository.save(entity);
    }
}
