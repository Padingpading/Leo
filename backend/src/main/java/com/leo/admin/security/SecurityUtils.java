package com.leo.admin.security;

import com.leo.admin.exception.UnauthorizedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static AuthUserPrincipal currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthUserPrincipal)) {
            throw new UnauthorizedException("Missing authentication token");
        }
        return (AuthUserPrincipal) authentication.getPrincipal();
    }
}
