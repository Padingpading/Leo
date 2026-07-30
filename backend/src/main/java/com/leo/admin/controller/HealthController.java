package com.leo.admin.controller;

import com.leo.admin.dto.health.HealthReq;
import com.leo.admin.dto.health.HealthVO;
import com.leo.admin.service.HealthService;
import javax.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {

    @Autowired
    private HealthService healthService;

    @PostMapping("/health")
    public HealthVO health(@Valid @RequestBody HealthReq req) {
        return healthService.check(req);
    }
}
