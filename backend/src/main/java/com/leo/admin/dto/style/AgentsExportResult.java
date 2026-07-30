package com.leo.admin.dto.style;

import java.util.ArrayList;
import java.util.List;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AgentsExportResult {
    private String exportDir;
    private String agentsMdPath;
    private String agentsMdContent;
    private Integer indexFileCount;
    @Builder.Default
    private List<String> indexFiles = new ArrayList<String>();
}
