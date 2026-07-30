package com.leo.admin.controller;

import com.leo.admin.common.ApiResponse;
import com.leo.admin.common.PageData;
import com.leo.admin.dto.user.UserCreateRequest;
import com.leo.admin.dto.user.UserOut;
import com.leo.admin.dto.user.UserUpdateRequest;
import com.leo.admin.security.RequirePermission;
import com.leo.admin.security.SecurityUtils;
import com.leo.admin.service.UserService;
import javax.validation.Valid;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping
    @RequirePermission("user:list")
    public ApiResponse<PageData<UserOut>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(value = "is_active", required = false) Boolean isActive,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(value = "page_size", defaultValue = "10") @Min(1) @Max(100) int pageSize
    ) {
        return ApiResponse.ok(userService.listUsers(keyword, isActive, page, pageSize));
    }

    @GetMapping("/{userId}")
    @RequirePermission("user:read")
    public ApiResponse<UserOut> get(@PathVariable Integer userId) {
        return ApiResponse.ok(userService.getUser(userId));
    }

    @PostMapping
    @RequirePermission("user:create")
    public ApiResponse<UserOut> create(@Valid @RequestBody UserCreateRequest request) {
        return ApiResponse.ok(userService.createUser(request), "User created");
    }

    @PutMapping("/{userId}")
    @RequirePermission("user:update")
    public ApiResponse<UserOut> update(
            @PathVariable Integer userId,
            @Valid @RequestBody UserUpdateRequest request
    ) {
        return ApiResponse.ok(userService.updateUser(userId, request), "User updated");
    }

    @DeleteMapping("/{userId}")
    @RequirePermission("user:delete")
    public ApiResponse<Void> delete(@PathVariable Integer userId) {
        userService.deleteUser(userId, SecurityUtils.currentUser().getId());
        return ApiResponse.ok(null, "User deleted");
    }
}
