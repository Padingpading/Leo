package com.leo.admin.dto.cs;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class CsItemStatsOut {

    private Integer itemTypes;
    private Integer totalQuantity;
    private BigDecimal totalBuffAsk;
    private BigDecimal totalBuffBid;
    private BigDecimal totalYoupin;
    private BigDecimal totalSteam;
    private BigDecimal totalSteamNet;
    private BigDecimal totalCost;
    private LocalDateTime lastSyncedAt;
    private List<CategoryStat> categoryStats;

    @Data
    @Builder
    public static class CategoryStat {
        private String category;
        private Integer itemTypes;
        private Integer quantity;
        private BigDecimal buffAskTotal;
        private BigDecimal youpinTotal;
        private BigDecimal steamTotal;
    }
}
