package com.leo.admin.dto.style;

import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class StyleConfigOut {
    private Integer id;
    private String category;
    private String name;
    private String content;
    private Integer sortOrder;
    private Integer agentPageConfigId;
    private String agentPageConfigName;
    private Integer codeStandardId;
    private String codeStandardName;
    private Boolean linkIndex;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
