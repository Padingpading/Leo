package com.leo.admin.dto.role;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PermissionOut {
    private Integer id;
    private String code;
    private String name;
    private String description;
}
