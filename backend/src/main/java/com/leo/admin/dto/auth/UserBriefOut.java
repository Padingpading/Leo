package com.leo.admin.dto.auth;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class UserBriefOut {
    private Integer id;
    private String username;
    private String email;
    private String fullName;
    private Boolean isSuperuser;
    private List<String> roles;
    private List<String> permissions;
}
