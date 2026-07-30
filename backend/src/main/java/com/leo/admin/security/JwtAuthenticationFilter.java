package com.leo.admin.security;

import com.leo.admin.entity.User;
import com.leo.admin.exception.UnauthorizedException;
import com.leo.admin.repository.UserRepository;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider jwtTokenProvider;
    private final UserRepository userRepository;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = header.substring(7).trim();
        try {
            Claims claims = jwtTokenProvider.parseToken(token);
            Integer userId = Integer.valueOf(claims.getSubject());
            User user = userRepository.findByIdWithRoles(userId)
                    .orElseThrow(() -> new UnauthorizedException("User not found"));
            if (!Boolean.TRUE.equals(user.getIsActive())) {
                throw new UnauthorizedException("User account is disabled");
            }
            AuthUserPrincipal principal = new AuthUserPrincipal(user);
            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    principal, null, principal.getAuthorities());
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        } catch (UnauthorizedException ex) {
            request.setAttribute("auth_error", ex.getMessage());
            SecurityContextHolder.clearContext();
        } catch (Exception ex) {
            request.setAttribute("auth_error", "Invalid or expired token");
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }
}
