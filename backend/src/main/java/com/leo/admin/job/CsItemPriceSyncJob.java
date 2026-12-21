package com.leo.admin.job;

import com.leo.admin.service.CsItemPriceSyncService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scheduled job to sync CS2 item prices (BUFF163, Youpin, Steam) every 2 hours.
 */
@Slf4j
@Component
public class CsItemPriceSyncJob {

    @Autowired
    private CsItemPriceSyncService csItemPriceSyncService;

    @Scheduled(cron = "0 0 */2 * * ?", zone = "Asia/Shanghai")
    public void syncPrices() {
        log.info("[[CsItemPriceSyncJob.syncPrices]] triggered");
        csItemPriceSyncService.syncPrices();
    }
}
