package com.leo.admin.dto.role;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class RoleCreateRequest {
    @NotBlank
    @Size(min = 2, max = 64)
    private String code;

    @NotBlank
    @Size(min = 2, max = 64)
    private String name;

    private String description;

    private List<Integer> permissionIds = new ArrayList<>();
}
