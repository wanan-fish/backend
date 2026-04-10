package com.demo.backend.auth.service;

import com.demo.backend.auth.dto.AuthLoginData;
import com.demo.backend.auth.dto.AuthUserDto;
import com.demo.backend.auth.dto.LoginRequest;
import com.demo.backend.auth.dto.RegisterRequest;
import com.demo.backend.auth.persistence.UserAccountEntity;
import com.demo.backend.auth.repository.UserAccountRepository;
import com.demo.backend.common.UnauthorizedException;
import jakarta.servlet.http.HttpSession;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final String SESSION_USER_ID = "AUTH_USER_ID";

    private final UserAccountRepository userAccountRepository;
    private final PasswordHashService passwordHashService;

    public AuthService(UserAccountRepository userAccountRepository, PasswordHashService passwordHashService) {
        this.userAccountRepository = userAccountRepository;
        this.passwordHashService = passwordHashService;
    }

    @Transactional
    public AuthLoginData register(RegisterRequest request, HttpSession session) {
        if (userAccountRepository.existsByUsername(request.username())) {
            throw new IllegalArgumentException("用户名已存在");
        }
        if (userAccountRepository.existsByEmail(request.email())) {
            throw new IllegalArgumentException("邮箱已存在");
        }

        UserAccountEntity entity = new UserAccountEntity();
        entity.setUsername(request.username().trim());
        entity.setPasswordHash(passwordHashService.hash(request.password()));
        entity.setEmail(request.email().trim());
        entity.setRoleId("admin");
        UserAccountEntity saved = userAccountRepository.save(entity);

        session.setAttribute(SESSION_USER_ID, saved.getId());
        return new AuthLoginData(UUID.randomUUID().toString(), toUser(saved));
    }

    @Transactional(readOnly = true)
    public AuthLoginData login(LoginRequest request, HttpSession session) {
        UserAccountEntity user = userAccountRepository.findByUsername(request.username().trim())
                .orElseThrow(() -> new IllegalArgumentException("账号或密码错误"));

        if (!passwordHashService.matches(request.password(), user.getPasswordHash())) {
            throw new IllegalArgumentException("账号或密码错误");
        }

        session.setAttribute(SESSION_USER_ID, user.getId());
        return new AuthLoginData(UUID.randomUUID().toString(), toUser(user));
    }

    @Transactional(readOnly = true)
    public AuthUserDto me(HttpSession session) {
        Long userId = extractUserId(session);
        UserAccountEntity user = userAccountRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("登录状态已失效，请重新登录"));
        return toUser(user);
    }

    public void logout(HttpSession session) {
        session.invalidate();
    }

    private Long extractUserId(HttpSession session) {
        Object value = session.getAttribute(SESSION_USER_ID);
        if (value instanceof Long userId) {
            return userId;
        }
        throw new UnauthorizedException("未登录或登录已过期");
    }

    private AuthUserDto toUser(UserAccountEntity entity) {
        String roleId = entity.getRoleId();
        if (roleId == null || roleId.isBlank()) {
            roleId = "admin";
        }
        return new AuthUserDto(entity.getId(), entity.getUsername(), entity.getEmail(), roleId);
    }
}
