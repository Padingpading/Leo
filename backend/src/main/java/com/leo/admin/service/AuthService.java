package com.leo.admin.service;

import com.leo.admin.dto.auth.LoginOut;
import com.leo.admin.dto.auth.LoginRequest;
import com.leo.admin.dto.auth.UserBriefOut;
import com.leo.admin.entity.Permission;
import com.leo.admin.entity.Role;
import com.leo.admin.entity.User;
import com.leo.admin.exception.BadRequestException;
import com.leo.admin.exception.UnauthorizedException;
import com.leo.admin.repository.UserRepository;
import com.leo.admin.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeSet;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    @Transactional(readOnly = true)
    public LoginOut login(LoginRequest request) {
        User user = userRepository.findByUsernameWithRoles(request.getUsername())
                .orElse(null);
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getHashedPassword())) {
            throw new UnauthorizedException("Invalid username or password");
        }
        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new BadRequestException("User account is disabled");
        }

        Map<String, Object> extraClaims = new HashMap<String, Object>();
        extraClaims.put("username", user.getUsername());
        String token = jwtTokenProvider.createToken(String.valueOf(user.getId()), extraClaims);

        return LoginOut.builder()
                .accessToken(token)
                .tokenType("bearer")
                .expiresIn(jwtTokenProvider.getExpiresInSeconds())
                .user(toUserBrief(user))
                .build();
    }

    @Transactional(readOnly = true)
    public UserBriefOut me(Integer userId) {
        User user = userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new UnauthorizedException("User not found"));
        return toUserBrief(user);
    }

    public UserBriefOut toUserBrief(User user) {
        TreeSet<String> roles = new TreeSet<String>();
        TreeSet<String> permissions = new TreeSet<String>();
        for (Role role : user.getRoles()) {
            roles.add(role.getCode());
            for (Permission permission : role.getPermissions()) {
                permissions.add(permission.getCode());
            }
        }
        return UserBriefOut.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .isSuperuser(user.getIsSuperuser())
                .roles(new ArrayList<String>(roles))
                .permissions(new ArrayList<String>(permissions))
                .build();
    }
}
