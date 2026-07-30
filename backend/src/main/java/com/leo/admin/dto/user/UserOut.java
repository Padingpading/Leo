package com.leo.admin.dto.user;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class UserOut {
    private Integer id;
    private String username;
    private String email;
    private String fullName;
    private Boolean isActive;
    private Boolean isSuperuser;
    private List<RoleBriefOut> roles;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Data
    @Builder
    public static class RoleBriefOut {
        private Integer id;
        private String code;
        private String name;
    }
}
