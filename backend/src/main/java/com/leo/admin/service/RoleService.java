package com.leo.admin.service;

import com.leo.admin.dto.role.PermissionOut;
import com.leo.admin.dto.role.RoleCreateRequest;
import com.leo.admin.dto.role.RoleOut;
import com.leo.admin.dto.role.RoleUpdateRequest;
import com.leo.admin.entity.Permission;
import com.leo.admin.entity.Role;
import com.leo.admin.exception.ConflictException;
import com.leo.admin.exception.NotFoundException;
import com.leo.admin.repository.PermissionRepository;
import com.leo.admin.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RoleService {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;

    @Transactional(readOnly = true)
    public List<RoleOut> listRoles() {
        return roleRepository.findAllWithPermissions().stream()
                .map(this::toOut)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<PermissionOut> listPermissions() {
        return permissionRepository.findAllByOrderByIdAsc().stream()
                .map(this::toPermissionOut)
                .collect(Collectors.toList());
    }

    @Transactional
    public RoleOut createRole(RoleCreateRequest request) {
        if (roleRepository.findByCode(request.getCode()).isPresent()) {
            throw new ConflictException("Role code already exists");
        }
        Set<Permission> permissions = resolvePermissions(request.getPermissionIds());
        Role role = new Role();
        role.setCode(request.getCode());
        role.setName(request.getName());
        role.setDescription(request.getDescription());
        role.setPermissions(permissions);
        Role saved = roleRepository.save(role);
        return toOut(roleRepository.findByIdWithPermissions(saved.getId()).orElse(saved));
    }

    @Transactional
    public RoleOut updateRole(Integer roleId, RoleUpdateRequest request) {
        Role role = roleRepository.findByIdWithPermissions(roleId)
                .orElseThrow(() -> new NotFoundException("Role not found"));

        if (request.getName() != null) {
            role.setName(request.getName());
        }
        if (request.getDescription() != null) {
            role.setDescription(request.getDescription());
        }
        if (request.getPermissionIds() != null) {
            role.setPermissions(resolvePermissions(request.getPermissionIds()));
        }

        roleRepository.save(role);
        return toOut(roleRepository.findByIdWithPermissions(roleId).orElse(role));
    }

    @Transactional
    public void deleteRole(Integer roleId) {
        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new NotFoundException("Role not found"));
        if ("admin".equals(role.getCode())) {
            throw new ConflictException("Cannot delete built-in admin role");
        }
        roleRepository.delete(role);
    }

    private Set<Permission> resolvePermissions(List<Integer> permissionIds) {
        if (permissionIds == null || permissionIds.isEmpty()) {
            return new HashSet<>();
        }
        List<Integer> distinct = permissionIds.stream().distinct().collect(Collectors.toList());
        List<Permission> permissions = permissionRepository.findByIdIn(distinct);
        if (permissions.size() != distinct.size()) {
            throw new NotFoundException("One or more permissions not found");
        }
        return new HashSet<>(permissions);
    }

    private RoleOut toOut(Role role) {
        List<PermissionOut> permissions = role.getPermissions().stream()
                .map(this::toPermissionOut)
                .collect(Collectors.toList());
        return RoleOut.builder()
                .id(role.getId())
                .code(role.getCode())
                .name(role.getName())
                .description(role.getDescription())
                .permissions(permissions)
                .createdAt(role.getCreatedAt())
                .updatedAt(role.getUpdatedAt())
                .build();
    }

    private PermissionOut toPermissionOut(Permission permission) {
        return PermissionOut.builder()
                .id(permission.getId())
                .code(permission.getCode())
                .name(permission.getName())
                .description(permission.getDescription())
                .build();
    }
}
