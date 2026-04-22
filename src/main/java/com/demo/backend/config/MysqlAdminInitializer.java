package com.demo.backend.config;

import com.demo.backend.auth.persistence.UserAccountEntity;
import com.demo.backend.auth.repository.UserAccountRepository;
import com.demo.backend.auth.service.PasswordHashService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("mysql")
public class MysqlAdminInitializer {

    private static final Logger log = LoggerFactory.getLogger(MysqlAdminInitializer.class);

    private final UserAccountRepository userAccountRepository;
    private final PasswordHashService passwordHashService;
    private final boolean enabled;
    private final String username;
    private final String password;
    private final String email;
    private final String roleId;

    public MysqlAdminInitializer(
            UserAccountRepository userAccountRepository,
            PasswordHashService passwordHashService,
            @Value("${app.bootstrap.admin.enabled:true}") boolean enabled,
            @Value("${app.bootstrap.admin.username:admin}") String username,
            @Value("${app.bootstrap.admin.password:123456}") String password,
            @Value("${app.bootstrap.admin.email:admin@example.com}") String email,
            @Value("${app.bootstrap.admin.role-id:admin}") String roleId
    ) {
        this.userAccountRepository = userAccountRepository;
        this.passwordHashService = passwordHashService;
        this.enabled = enabled;
        this.username = username;
        this.password = password;
        this.email = email;
        this.roleId = roleId;
    }

    @Bean
    public CommandLineRunner initMysqlAdmin() {
        return args -> {
            if (!enabled) {
                return;
            }

            String normalizedUsername = requireText(username, "app.bootstrap.admin.username");
            String normalizedPassword = requireText(password, "app.bootstrap.admin.password");
            String normalizedEmail = requireText(email, "app.bootstrap.admin.email");
            String normalizedRoleId = requireText(roleId, "app.bootstrap.admin.role-id");

            if (userAccountRepository.existsByUsername(normalizedUsername)) {
                return;
            }
            if (userAccountRepository.existsByEmail(normalizedEmail)) {
                log.warn("Skip admin bootstrap because email '{}' is already used", normalizedEmail);
                return;
            }

            UserAccountEntity entity = new UserAccountEntity();
            entity.setUsername(normalizedUsername);
            entity.setPasswordHash(passwordHashService.hash(normalizedPassword));
            entity.setEmail(normalizedEmail);
            entity.setRoleId(normalizedRoleId);
            userAccountRepository.save(entity);

            log.info("Bootstrap admin account created: '{}'", normalizedUsername);
        };
    }

    private String requireText(String value, String key) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalStateException("Missing required config: " + key);
        }
        return value.trim();
    }
}
