package com.leo.admin.dto.style;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class AgentsPagePreviewOut {

    private Integer id;

    private String name;

    @JsonProperty("link_index")
    private Boolean linkIndex;

    /** 与导出 AGENTS.md 中该页章节一致的 Markdown */
    private String markdown;
}
