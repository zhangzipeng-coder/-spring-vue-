package com.shiguang.mall.controller;

import com.shiguang.mall.common.ApiResponse;
import com.shiguang.mall.dto.Dtos;
import com.shiguang.mall.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ApiResponse<Map<String, Object>> register(@Valid @RequestBody Dtos.RegisterReq req, HttpServletRequest request) {
        return ApiResponse.ok(authService.register(req, clientIp(request)));
    }

    @PostMapping("/login")
    public ApiResponse<Map<String, Object>> login(@Valid @RequestBody Dtos.LoginReq req, HttpServletRequest request) {
        return ApiResponse.ok(authService.login(req, clientIp(request)));
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) return forwarded.split(",")[0].trim();
        return request.getRemoteAddr();
    }
}
