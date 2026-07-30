package com.leo.admin.dto.user;

import javax.validation.constraints.Email;
import javax.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class UserUpdateRequest {
    @Email
    private String email;

    @Size(max = 128)
    private String fullName;

    private Boolean isActive;

    @Size(min = 6, max = 128)
    private String password;

    private List<Integer> roleIds;
}
