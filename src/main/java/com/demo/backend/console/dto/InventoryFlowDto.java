package com.demo.backend.console.dto;

public record InventoryFlowDto(
        String id,
        String book,
        String type,
        Integer count,
        String operator,
        String time
) {
}
