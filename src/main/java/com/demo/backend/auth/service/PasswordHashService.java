package com.demo.backend.auth.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import org.springframework.stereotype.Service;

@Service
public class PasswordHashService {

    public String hash(String plain) {
        if (plain == null) {
            throw new IllegalArgumentException("密码不能为空");
        }
        return digest(plain.trim());
    }

    public boolean matches(String plain, String hashed) {
        if (plain == null || hashed == null) {
            return false;
        }
        return digest(plain.trim()).equals(hashed);
    }

    private String digest(String value) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(value.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(bytes);
        } catch (Exception ex) {
            throw new IllegalStateException("密码加密失败", ex);
        }
    }
}
