package com.leo.admin.dto.cs;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class CsItemOut {

    private Integer id;
    private String name;
    private String marketHashName;
    private String category;
    private String wear;
    private String imageUrl;
    private Integer quantity;
    private BigDecimal buffAskPrice;
    private BigDecimal buffBidPrice;
    private BigDecimal youpinPrice;
    private BigDecimal steamPrice;
    private BigDecimal costPrice;
    private BigDecimal buffAskTotal;
    private BigDecimal buffBidTotal;
    private BigDecimal youpinTotal;
    private BigDecimal steamTotal;
    private BigDecimal costTotal;
    private String remark;
    private LocalDateTime priceSyncedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
