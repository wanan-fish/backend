package com.demo.backend.permission.dto;

public record CustomPageConfigDto(
        String id,
        String name,
        String code,
        String icon,
        Integer status,
        String description,
        String createdAt,
        String updatedAt
) {
}
