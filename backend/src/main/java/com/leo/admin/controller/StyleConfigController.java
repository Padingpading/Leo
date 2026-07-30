package com.leo.admin.controller;

import com.leo.admin.common.ApiResponse;
import com.leo.admin.common.PageData;
import com.leo.admin.config.AgentsGuideExporter;
import com.leo.admin.config.AgentsGuideFileImporter;
import com.leo.admin.dto.style.AgentsExportResult;
import com.leo.admin.dto.style.AgentsPagePreviewOut;
import com.leo.admin.dto.style.StyleConfigCreateRequest;
import com.leo.admin.dto.style.StyleConfigOut;
import com.leo.admin.dto.style.StyleConfigUpdateRequest;
import com.leo.admin.exception.BadRequestException;
import com.leo.admin.service.StyleConfigService;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import javax.validation.Valid;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/style-configs")
@RequiredArgsConstructor
public class StyleConfigController {

    private final StyleConfigService styleConfigService;
    private final AgentsGuideExporter agentsGuideExporter;
    private final AgentsGuideFileImporter agentsGuideFileImporter;

    @GetMapping
    public ApiResponse<PageData<StyleConfigOut>> list(
            @RequestParam String category,
            @RequestParam(required = false) String keyword,
            @RequestParam(value = "code_standard_id", required = false) Integer codeStandardId,
            @RequestParam(value = "agent_page_config_id", required = false) Integer agentPageConfigId,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(value = "page_size", defaultValue = "10") @Min(1) @Max(100) int pageSize
    ) {
        return ApiResponse.ok(styleConfigService.list(
                category, keyword, codeStandardId, agentPageConfigId, page, pageSize));
    }

    @PostMapping
    public ApiResponse<StyleConfigOut> create(@Valid @RequestBody StyleConfigCreateRequest request) {
        return ApiResponse.ok(styleConfigService.create(request), "Style config created");
    }

    @PutMapping("/{id}")
    public ApiResponse<StyleConfigOut> update(
            @PathVariable Integer id,
            @RequestParam @NotBlank String category,
            @Valid @RequestBody StyleConfigUpdateRequest request
    ) {
        return ApiResponse.ok(styleConfigService.update(id, category, request), "Style config updated");
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(
            @PathVariable Integer id,
            @RequestParam @NotBlank String category
    ) {
        styleConfigService.delete(id, category);
        return ApiResponse.ok(null, "Style config deleted");
    }

    /** 预览全部页面配置（AGENTS.md + 各具体索引全文，不写磁盘） */
    @GetMapping("/agent-pages/preview-all")
    public ApiResponse<AgentsPagePreviewOut> previewAllAgentPages() {
        return ApiResponse.ok(agentsGuideExporter.previewAll());
    }

    /** 预览页面配置对应章节 Markdown（与 export-agents 写入 AGENTS.md 的该节一致） */
    @GetMapping("/agent-pages/{id}/preview")
    public ApiResponse<AgentsPagePreviewOut> previewAgentPage(@PathVariable Integer id) {
        return ApiResponse.ok(agentsGuideExporter.previewPage(id));
    }

    /** 清空并重新导入内置种子（硬编码）到三张表 */
    @PostMapping("/import-agents")
    public ApiResponse<Map<String, Integer>> importAgents() {
        int count = styleConfigService.reimportAgentsGuide();
        return ApiResponse.ok(Collections.singletonMap("count", count), "Agents guide imported");
    }

    /**
     * 从本地 AGENTS.md 文件解析导入三张表。
     * 默认读取 app.agents.import-path（D:/wanma/rpatask/AGENTS.md），
     * 也可传 path 覆盖。
     */
    @PostMapping("/import-agents-file")
    public ApiResponse<Map<String, Object>> importAgentsFile(
            @RequestParam(required = false) String path
    ) {
        int count;
        String usedPath;
        if (path != null && !path.trim().isEmpty()) {
            usedPath = path.trim();
            count = agentsGuideFileImporter.importFromPath(Paths.get(usedPath));
        } else {
            usedPath = "configured:app.agents.import-path";
            count = agentsGuideFileImporter.importFromConfiguredPath();
        }
        Map<String, Object> data = new HashMap<String, Object>();
        data.put("count", count);
        data.put("path", usedPath);
        return ApiResponse.ok(data, "Agents guide imported from file");
    }

    /**
     * 根据库数据反推 AGENTS.md：原则/工具速查/禁止写入主文件；
     * 各具体索引单独写入 indexes/*.md，并由 AGENTS.md 索引表链接。
     */
    @PostMapping("/export-agents")
    public ApiResponse<AgentsExportResult> exportAgents() {
        try {
            return ApiResponse.ok(agentsGuideExporter.exportToDisk(), "Agents guide exported");
        } catch (IOException e) {
            throw new BadRequestException("Export failed: " + e.getMessage());
        }
    }
}
