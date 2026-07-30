package com.leo.admin.service;

import com.leo.admin.common.PageData;
import com.leo.admin.dto.user.UserCreateRequest;
import com.leo.admin.dto.user.UserOut;
import com.leo.admin.dto.user.UserUpdateRequest;
import com.leo.admin.entity.Role;
import com.leo.admin.entity.User;
import com.leo.admin.exception.ConflictException;
import com.leo.admin.exception.NotFoundException;
import com.leo.admin.repository.RoleRepository;
import com.leo.admin.repository.UserRepository;
import javax.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public UserOut getUser(Integer userId) {
        User user = userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        return toOut(user);
    }

    @Transactional(readOnly = true)
    public PageData<UserOut> listUsers(String keyword, Boolean isActive, int page, int pageSize) {
        Specification<User> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (keyword != null && !keyword.trim().isEmpty()) {
                String like = "%" + keyword.trim() + "%";
                predicates.add(cb.or(
                        cb.like(root.get("username"), like),
                        cb.like(root.get("email"), like),
                        cb.like(root.get("fullName"), like)
                ));
            }
            if (isActive != null) {
                predicates.add(cb.equal(root.get("isActive"), isActive));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<User> result = userRepository.findAll(
                spec,
                PageRequest.of(page - 1, pageSize, Sort.by(Sort.Direction.DESC, "id"))
        );

        List<UserOut> items = result.getContent().stream()
                .map(u -> userRepository.findByIdWithRoles(u.getId()).orElse(u))
                .map(this::toOut)
                .collect(Collectors.toList());

        return new PageData<>(items, result.getTotalElements(), page, pageSize);
    }

    @Transactional
    public UserOut createUser(UserCreateRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new ConflictException("Username already exists");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ConflictException("Email already exists");
        }

        Set<Role> roles = resolveRoles(request.getRoleIds());
        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setHashedPassword(passwordEncoder.encode(request.getPassword()));
        user.setFullName(request.getFullName());
        user.setIsActive(request.getIsActive() == null || request.getIsActive());
        user.setIsSuperuser(false);
        user.setRoles(roles);

        User saved = userRepository.save(user);
        return toOut(userRepository.findByIdWithRoles(saved.getId()).orElse(saved));
    }

    @Transactional
    public UserOut updateUser(Integer userId, UserUpdateRequest request) {
        User user = userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));

        if (request.getEmail() != null && !request.getEmail().equals(user.getEmail())) {
            if (userRepository.existsByEmailAndIdNot(request.getEmail(), userId)) {
                throw new ConflictException("Email already exists");
            }
            user.setEmail(request.getEmail());
        }
        if (request.getFullName() != null) {
            user.setFullName(request.getFullName());
        }
        if (request.getIsActive() != null) {
            user.setIsActive(request.getIsActive());
        }
        if (request.getPassword() != null && !request.getPassword().trim().isEmpty()) {
            user.setHashedPassword(passwordEncoder.encode(request.getPassword()));
        }
        if (request.getRoleIds() != null) {
            user.setRoles(resolveRoles(request.getRoleIds()));
        }

        userRepository.save(user);
        return toOut(userRepository.findByIdWithRoles(userId).orElse(user));
    }

    @Transactional
    public void deleteUser(Integer userId, Integer operatorId) {
        if (userId.equals(operatorId)) {
            throw new ConflictException("Cannot delete your own account");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        if (Boolean.TRUE.equals(user.getIsSuperuser())) {
            throw new ConflictException("Cannot delete superuser account");
        }
        userRepository.delete(user);
    }

    private Set<Role> resolveRoles(List<Integer> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return new HashSet<>();
        }
        List<Integer> distinct = roleIds.stream().distinct().collect(Collectors.toList());
        List<Role> roles = roleRepository.findByIdIn(distinct);
        if (roles.size() != distinct.size()) {
            throw new NotFoundException("One or more roles not found");
        }
        return new HashSet<>(roles);
    }

    private UserOut toOut(User user) {
        List<UserOut.RoleBriefOut> roles = user.getRoles().stream()
                .map(r -> UserOut.RoleBriefOut.builder()
                        .id(r.getId())
                        .code(r.getCode())
                        .name(r.getName())
                        .build())
                .collect(Collectors.toList());
        return UserOut.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .isActive(user.getIsActive())
                .isSuperuser(user.getIsSuperuser())
                .roles(roles)
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }
}
