package com.demo.backend.console.dto;

public record PublisherDto(
        String name,
        String contact,
        String phone,
        Integer bookCount
) {
}
