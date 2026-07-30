package com.leo.admin.service;

import com.leo.admin.config.AppProperties;
import com.leo.admin.dto.health.HealthReq;
import com.leo.admin.dto.health.HealthVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class HealthService {

    @Autowired
    private AppProperties appProperties;

    public HealthVO check(HealthReq req) {
        log.info("[[HealthService.check]] 健康检查 user_id:{}", req.getUserId());

        HealthVO vo = new HealthVO();
        vo.setStatus("ok");
        vo.setApp(appProperties.getName());
        vo.setOrm("Spring Data JPA + MySQL");
        vo.setUserId(req.getUserId());
        return vo;
    }
}
