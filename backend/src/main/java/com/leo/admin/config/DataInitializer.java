package com.leo.admin.config;

import com.leo.admin.entity.Permission;
import com.leo.admin.entity.Role;
import com.leo.admin.entity.User;
import com.leo.admin.repository.PermissionRepository;
import com.leo.admin.repository.RoleRepository;
import com.leo.admin.repository.UserRepository;
import com.leo.admin.service.StyleConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private static final List<String[]> DEFAULT_PERMISSIONS = Arrays.asList(
            new String[]{"user:list", "List users"},
            new String[]{"user:read", "View user"},
            new String[]{"user:create", "Create user"},
            new String[]{"user:update", "Update user"},
            new String[]{"user:delete", "Delete user"},
            new String[]{"role:list", "List roles"},
            new String[]{"role:create", "Create role"},
            new String[]{"role:update", "Update role"},
            new String[]{"role:delete", "Delete role"},
            new String[]{"movie:list", "List movies"},
            new String[]{"movie:read", "View movie"},
            new String[]{"movie:create", "Create movie"},
            new String[]{"movie:update", "Update movie"},
            new String[]{"movie:delete", "Delete movie"},
            new String[]{"cs:list", "List CS items"},
            new String[]{"cs:read", "View CS item"},
            new String[]{"cs:create", "Create CS item"},
            new String[]{"cs:update", "Update CS item"},
            new String[]{"cs:delete", "Delete CS item"}
    );

    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final StyleConfigService styleConfigService;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        List<Permission> permissions = syncPermissions();
        if (userRepository.count() > 0) {
            attachRolePermissions(permissions);
            log.info("Data seed skipped (users exist); permissions synced");
        } else {
            seedUsersAndRoles(permissions);
        }
        styleConfigService.seedIfEmpty();
    }

    private void seedUsersAndRoles(List<Permission> permissions) {
        Role adminRole = new Role();
        adminRole.setCode("admin");
        adminRole.setName("Administrator");
        adminRole.setDescription("Full system access");
        adminRole.setPermissions(new HashSet<Permission>(permissions));

        Role viewerRole = new Role();
        viewerRole.setCode("viewer");
        viewerRole.setName("Viewer");
        viewerRole.setDescription("Read-only access");
        viewerRole.setPermissions(permissions.stream()
                .filter(p -> p.getCode().endsWith(":list") || p.getCode().endsWith(":read"))
                .collect(Collectors.toCollection(HashSet::new)));

        roleRepository.saveAll(Arrays.asList(adminRole, viewerRole));

        User admin = new User();
        admin.setUsername("admin");
        admin.setEmail("admin@leo.local");
        admin.setHashedPassword(passwordEncoder.encode("Admin@123"));
        admin.setFullName("System Admin");
        admin.setIsActive(true);
        admin.setIsSuperuser(true);
        admin.setRoles(new HashSet<Role>(Collections.singletonList(adminRole)));

        User viewer = new User();
        viewer.setUsername("viewer");
        viewer.setEmail("viewer@leo.local");
        viewer.setHashedPassword(passwordEncoder.encode("Viewer@123"));
        viewer.setFullName("Demo Viewer");
        viewer.setIsActive(true);
        viewer.setIsSuperuser(false);
        viewer.setRoles(new HashSet<Role>(Collections.singletonList(viewerRole)));

        userRepository.saveAll(Arrays.asList(admin, viewer));
        log.info("Seeded default admin/viewer users and RBAC data");
    }

    private List<Permission> syncPermissions() {
        Map<String, Permission> existing = new HashMap<String, Permission>();
        for (Permission permission : permissionRepository.findAll()) {
            existing.put(permission.getCode(), permission);
        }

        List<Permission> ordered = new ArrayList<Permission>();
        for (String[] item : DEFAULT_PERMISSIONS) {
            String code = item[0];
            String name = item[1];
            Permission permission = existing.get(code);
            if (permission == null) {
                permission = new Permission();
                permission.setCode(code);
                permission.setName(name);
                permission.setDescription(name);
                permission = permissionRepository.save(permission);
                existing.put(code, permission);
            }
            ordered.add(permission);
        }
        return ordered;
    }

    private void attachRolePermissions(List<Permission> permissions) {
        roleRepository.findByCodeWithPermissions("admin").ifPresent(adminRole -> {
            Set<String> owned = adminRole.getPermissions().stream()
                    .map(Permission::getCode)
                    .collect(Collectors.toSet());
            for (Permission permission : permissions) {
                if (!owned.contains(permission.getCode())) {
                    adminRole.getPermissions().add(permission);
                }
            }
            roleRepository.save(adminRole);
        });

        roleRepository.findByCodeWithPermissions("viewer").ifPresent(viewerRole -> {
            Set<String> owned = viewerRole.getPermissions().stream()
                    .map(Permission::getCode)
                    .collect(Collectors.toSet());
            for (Permission permission : permissions) {
                String code = permission.getCode();
                if ((code.endsWith(":list") || code.endsWith(":read")) && !owned.contains(code)) {
                    viewerRole.getPermissions().add(permission);
                }
            }
            roleRepository.save(viewerRole);
        });
    }
}
