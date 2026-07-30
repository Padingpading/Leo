package com.leo.admin.controller;

import com.leo.admin.common.ApiResponse;
import com.leo.admin.dto.auth.LoginOut;
import com.leo.admin.dto.auth.LoginRequest;
import com.leo.admin.dto.auth.UserBriefOut;
import com.leo.admin.security.SecurityUtils;
import com.leo.admin.service.AuthService;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public ApiResponse<LoginOut> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(authService.login(request));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout() {
        SecurityUtils.currentUser();
        return ApiResponse.ok(null, "Logged out");
    }

    @GetMapping("/me")
    public ApiResponse<UserBriefOut> me() {
        return ApiResponse.ok(authService.me(SecurityUtils.currentUser().getId()));
    }
}
