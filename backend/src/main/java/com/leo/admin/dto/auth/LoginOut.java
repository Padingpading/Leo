package com.leo.admin.dto.auth;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class LoginOut {
    private String accessToken;
    @Builder.Default
    private String tokenType = "bearer";
    private Integer expiresIn;
    private UserBriefOut user;
}
