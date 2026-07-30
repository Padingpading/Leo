package com.leo.admin.security;

import com.leo.admin.entity.Permission;
import com.leo.admin.entity.Role;
import com.leo.admin.entity.User;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Getter
public class AuthUserPrincipal implements UserDetails {

    private final Integer id;
    private final String username;
    private final String password;
    private final boolean active;
    private final boolean superuser;
    private final Set<String> permissionCodes;
    private final Set<String> roleCodes;
    private final Collection<? extends GrantedAuthority> authorities;

    public AuthUserPrincipal(User user) {
        this.id = user.getId();
        this.username = user.getUsername();
        this.password = user.getHashedPassword();
        this.active = Boolean.TRUE.equals(user.getIsActive());
        this.superuser = Boolean.TRUE.equals(user.getIsSuperuser());

        Set<String> roles = new HashSet<>();
        Set<String> perms = new HashSet<>();
        for (Role role : user.getRoles()) {
            roles.add(role.getCode());
            for (Permission permission : role.getPermissions()) {
                perms.add(permission.getCode());
            }
        }
        this.roleCodes = roles;
        this.permissionCodes = perms;
        this.authorities = perms.stream()
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toSet());
    }

    public boolean hasAllPermissions(String... codes) {
        if (superuser) {
            return true;
        }
        for (String code : codes) {
            if (!permissionCodes.contains(code)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return active;
    }
}
