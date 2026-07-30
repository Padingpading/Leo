package com.leo.admin.dto.role;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class RoleOut {
    private Integer id;
    private String code;
    private String name;
    private String description;
    private List<PermissionOut> permissions;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
