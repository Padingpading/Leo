package com.leo.admin.controller;

import com.leo.admin.common.ApiResponse;
import com.leo.admin.dto.role.PermissionOut;
import com.leo.admin.dto.role.RoleCreateRequest;
import com.leo.admin.dto.role.RoleOut;
import com.leo.admin.dto.role.RoleUpdateRequest;
import com.leo.admin.security.RequirePermission;
import com.leo.admin.service.RoleService;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/roles")
@RequiredArgsConstructor
public class RoleController {

    private final RoleService roleService;

    @GetMapping
    @RequirePermission("role:list")
    public ApiResponse<List<RoleOut>> list() {
        return ApiResponse.ok(roleService.listRoles());
    }

    @GetMapping("/permissions")
    @RequirePermission("role:list")
    public ApiResponse<List<PermissionOut>> listPermissions() {
        return ApiResponse.ok(roleService.listPermissions());
    }

    @PostMapping
    @RequirePermission("role:create")
    public ApiResponse<RoleOut> create(@Valid @RequestBody RoleCreateRequest request) {
        return ApiResponse.ok(roleService.createRole(request), "Role created");
    }

    @PutMapping("/{roleId}")
    @RequirePermission("role:update")
    public ApiResponse<RoleOut> update(
            @PathVariable Integer roleId,
            @Valid @RequestBody RoleUpdateRequest request
    ) {
        return ApiResponse.ok(roleService.updateRole(roleId, request), "Role updated");
    }

    @DeleteMapping("/{roleId}")
    @RequirePermission("role:delete")
    public ApiResponse<Void> delete(@PathVariable Integer roleId) {
        roleService.deleteRole(roleId);
        return ApiResponse.ok(null, "Role deleted");
    }
}
