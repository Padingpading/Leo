package com.leo.admin.dto.style;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import lombok.Data;

@Data
public class StyleConfigCreateRequest {

    @NotBlank
    @Size(max = 64)
    private String category;

    @NotBlank
    @Size(max = 256)
    private String name;

    /** 页面配置允许为空；规范/配置项必填 */
    private String content;

    private Integer sortOrder = 0;

    /** 代码规范配置必选：关联 Agent 页面配置 */
    private Integer agentPageConfigId;

    /** 代码规范配置项必选：关联代码规范配置 */
    private Integer codeStandardId;

    /** 是否关联索引（仅 Agent 页面配置使用，默认 true） */
    private Boolean linkIndex = true;
}