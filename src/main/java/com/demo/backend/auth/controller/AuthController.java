package com.demo.backend.auth.controller;

import com.demo.backend.auth.dto.AuthLoginData;
import com.demo.backend.auth.dto.AuthUserDto;
import com.demo.backend.auth.dto.LoginRequest;
import com.demo.backend.auth.dto.RegisterRequest;
import com.demo.backend.auth.service.AuthService;
import com.demo.backend.common.ApiResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ApiResponse<AuthLoginData> register(@Valid @RequestBody RegisterRequest request, HttpSession session) {
        return ApiResponse.success(authService.register(request, session));
    }

    @PostMapping("/login")
    public ApiResponse<AuthLoginData> login(@Valid @RequestBody LoginRequest request, HttpSession session) {
        return ApiResponse.success(authService.login(request, session));
    }

    @PostMapping("/logout")
    public ApiResponse<Boolean> logout(HttpSession session) {
        authService.logout(session);
        return ApiResponse.success(true);
    }

    @GetMapping("/me")
    public ApiResponse<AuthUserDto> me(HttpSession session) {
        return ApiResponse.success(authService.me(session));
    }
}
