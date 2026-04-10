package com.demo.backend.auth.dto;

public record AuthUserDto(Long id, String username, String email, String roleId) {
}
