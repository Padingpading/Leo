package com.leo.admin.dto.health;

import javax.validation.constraints.NotNull;
import lombok.Data;

@Data
public class HealthReq {

    /** 用户 id */
    @NotNull
    private Integer userId;
}
