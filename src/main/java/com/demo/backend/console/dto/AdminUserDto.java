package com.demo.backend.console.dto;

public record AdminUserDto(
        Long id,
        String username,
        String name,
        String email,
        String role,
        String status,
        String loginAt
) {
}
