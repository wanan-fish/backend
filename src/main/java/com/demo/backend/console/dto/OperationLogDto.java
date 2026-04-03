package com.demo.backend.console.dto;

public record OperationLogDto(
        String operator,
        String module,
        String action,
        String ip,
        String time
) {
}
