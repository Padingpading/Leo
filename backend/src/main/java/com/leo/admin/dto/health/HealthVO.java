package com.leo.admin.dto.health;

import lombok.Data;

@Data
public class HealthVO {

    private String status;
    private String app;
    private String orm;
    private Integer userId;
}
