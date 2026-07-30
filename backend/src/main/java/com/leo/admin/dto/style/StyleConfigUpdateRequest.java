package com.leo.admin.dto.style;

import javax.validation.constraints.Size;
import lombok.Data;

@Data
public class StyleConfigUpdateRequest {

    @Size(max = 256)
    private String name;

    private String content;

    private Integer sortOrder;

    private Integer agentPageConfigId;

    private Integer codeStandardId;

    private Boolean linkIndex;
}
