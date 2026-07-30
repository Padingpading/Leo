package com.leo.admin.security;

import com.leo.admin.exception.ForbiddenException;
import com.leo.admin.exception.UnauthorizedException;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class PermissionAspect {

    @Before("@annotation(requirePermission)")
    public void checkPermission(RequirePermission requirePermission) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthUserPrincipal)) {
            throw new UnauthorizedException("Missing authentication token");
        }
        AuthUserPrincipal principal = (AuthUserPrincipal) authentication.getPrincipal();
        if (!principal.hasAllPermissions(requirePermission.value())) {
            throw new ForbiddenException("Permission denied");
        }
    }
}
