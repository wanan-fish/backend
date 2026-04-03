package com.demo.backend.auth.dto;

public record AuthLoginData(String token, AuthUserDto user) {
}
