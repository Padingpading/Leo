package com.leo.admin.dto.role;

import javax.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class RoleUpdateRequest {
    @Size(min = 2, max = 64)
    private String name;

    private String description;

    private List<Integer> permissionIds;
}
