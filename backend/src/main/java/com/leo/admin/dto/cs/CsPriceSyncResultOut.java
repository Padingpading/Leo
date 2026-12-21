package com.leo.admin.dto.cs;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class CsPriceSyncResultOut {

    private Boolean runningSkipped;
    private Integer totalItems;
    private Integer updatedItems;
    private Integer buffHitCount;
    private Integer youpinHitCount;
    private Integer steamHitCount;
    private BigDecimal usdToCny;
    private LocalDateTime syncedAt;
    private Long durationMs;
    private List<String> warnings;
}
