package com.leo.admin.config;

import com.leo.admin.dto.style.AgentsExportResult;
import com.leo.admin.dto.style.AgentsPagePreviewOut;
import com.leo.admin.entity.AgentPageConfig;
import com.leo.admin.entity.CodeStandard;
import com.leo.admin.entity.CodeStandardItem;
import com.leo.admin.exception.NotFoundException;
import com.leo.admin.repository.AgentPageConfigRepository;
import com.leo.admin.repository.CodeStandardItemRepository;
import com.leo.admin.repository.CodeStandardRepository;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 根据库中三层配置反推 AGENTS.md：
 * 一级页面正文写入 AGENTS.md；「索引」下各具体索引单独成文件，并由 AGENTS.md 表格链接。
 */
@Component
@RequiredArgsConstructor
public class AgentsGuideExporter {

    private final AgentPageConfigRepository agentPageConfigRepository;
    private final CodeStandardRepository codeStandardRepository;
    private final CodeStandardItemRepository codeStandardItemRepository;
    private final AppProperties appProperties;

    @Transactional(readOnly = true)
    public AgentsExportResult exportToDisk() throws IOException {
        Path exportDir = resolveExportDir();
        Path indexDir = exportDir.resolve("indexes");
        Files.createDirectories(indexDir);

        GuideBuildResult built = buildGuide(false);
        List<String> writtenIndexFiles = new ArrayList<String>();
        for (Map.Entry<String, String> entry : built.indexFiles.entrySet()) {
            Path indexPath = indexDir.resolve(entry.getKey());
            Files.write(indexPath, entry.getValue().getBytes(StandardCharsets.UTF_8));
            writtenIndexFiles.add(indexPath.toAbsolutePath().normalize().toString());
        }

        Path agentsPath = exportDir.resolve("AGENTS.md");
        Files.write(agentsPath, built.agentsMarkdown.getBytes(StandardCharsets.UTF_8));

        return AgentsExportResult.builder()
                .exportDir(exportDir.toAbsolutePath().normalize().toString())
                .agentsMdPath(agentsPath.toAbsolutePath().normalize().toString())
                .agentsMdContent(built.agentsMarkdown)
                .indexFileCount(writtenIndexFiles.size())
                .indexFiles(writtenIndexFiles)
                .build();
    }

    /** 预览全部页面配置 Markdown（含各具体索引正文，不写磁盘） */
    @Transactional(readOnly = true)
    public AgentsPagePreviewOut previewAll() {
        GuideBuildResult built = buildGuide(true);
        AgentsPagePreviewOut out = new AgentsPagePreviewOut();
        out.setName("全部页面配置");
        out.setLinkIndex(false);
        out.setMarkdown(built.agentsMarkdown);
        return out;
    }

    /** 预览单页 Markdown（与导出写入 AGENTS.md 的该节内容一致） */
    @Transactional(readOnly = true)
    public AgentsPagePreviewOut previewPage(Integer pageId) {
        AgentPageConfig page = agentPageConfigRepository.findById(pageId)
                .orElseThrow(() -> new NotFoundException("Agent page config not found"));
        List<CodeStandard> standards = codeStandardRepository.findAll(
                Sort.by(Sort.Direction.ASC, "sortOrder", "id"));
        List<CodeStandardItem> items = codeStandardItemRepository.findAll(
                Sort.by(Sort.Direction.ASC, "sortOrder", "id"));
        Map<Integer, List<CodeStandard>> standardsByPage = groupStandardsByPage(standards);
        Map<Integer, List<CodeStandardItem>> itemsByStandard = groupItemsByStandard(items);
        List<CodeStandard> pageStandards = standardsByPage.get(page.getId());
        if (pageStandards == null) {
            pageStandards = Collections.emptyList();
        }
        AgentsPagePreviewOut out = new AgentsPagePreviewOut();
        out.setId(page.getId());
        out.setName(page.getName());
        out.setLinkIndex(Boolean.TRUE.equals(page.getLinkIndex()));
        out.setMarkdown(buildPageSectionMarkdown(page, pageStandards, itemsByStandard));
        return out;
    }

    /**
     * @param expandIndexes true 时在主文档后追加各 indexes/*.md 正文（预览用）
     */
    private GuideBuildResult buildGuide(boolean expandIndexes) {
        List<AgentPageConfig> pages = agentPageConfigRepository.findAll(
                Sort.by(Sort.Direction.ASC, "sortOrder", "id"));
        List<CodeStandard> standards = codeStandardRepository.findAll(
                Sort.by(Sort.Direction.ASC, "sortOrder", "id"));
        List<CodeStandardItem> items = codeStandardItemRepository.findAll(
                Sort.by(Sort.Direction.ASC, "sortOrder", "id"));

        Map<Integer, List<CodeStandard>> standardsByPage = groupStandardsByPage(standards);
        Map<Integer, List<CodeStandardItem>> itemsByStandard = groupItemsByStandard(items);

        StringBuilder agentsMd = new StringBuilder();
        agentsMd.append("# AGENTS.md · 代码风格规范\n\n");
        agentsMd.append("写本仓库代码时遵守下文。只约束**风格与写法**，不绑定具体业务类名。\n\n");
        agentsMd.append("---\n\n");

        Map<String, String> indexFiles = new LinkedHashMap<String, String>();

        for (AgentPageConfig page : pages) {
            List<CodeStandard> pageStandards = standardsByPage.get(page.getId());
            if (pageStandards == null) {
                pageStandards = Collections.emptyList();
            }
            agentsMd.append(buildPageSectionMarkdown(page, pageStandards, itemsByStandard));

            if (Boolean.TRUE.equals(page.getLinkIndex())) {
                for (CodeStandard standard : pageStandards) {
                    String fileName = toIndexFileName(standard.getName());
                    String indexMd = buildIndexFileMarkdown(
                            standard, itemsByStandard.get(standard.getId()));
                    indexFiles.put(fileName, indexMd);
                }
            }
        }

        agentsMd.append("---\n\n");
        agentsMd.append("新增风格约定时：能归入某一「具体索引」的放进去；真正跨域的才改文首「原则 / 工具速查 / 禁止」。\n");

        if (expandIndexes && !indexFiles.isEmpty()) {
            agentsMd.append("\n---\n\n");
            agentsMd.append("# 具体索引全文\n\n");
            for (Map.Entry<String, String> entry : indexFiles.entrySet()) {
                agentsMd.append(entry.getValue()).append("\n");
            }
        }

        GuideBuildResult result = new GuideBuildResult();
        result.agentsMarkdown = agentsMd.toString();
        result.indexFiles = indexFiles;
        return result;
    }

    private static class GuideBuildResult {
        private String agentsMarkdown;
        private Map<String, String> indexFiles;
    }

    /** 组装单页章节 Markdown（与写入 AGENTS.md 的该节一致） */
    private String buildPageSectionMarkdown(
            AgentPageConfig page,
            List<CodeStandard> pageStandards,
            Map<Integer, List<CodeStandardItem>> itemsByStandard
    ) {
        StringBuilder sb = new StringBuilder();
        if (Boolean.TRUE.equals(page.getLinkIndex())) {
            sb.append("## ").append(page.getName()).append("\n\n");
            if (page.getContent() != null && !page.getContent().trim().isEmpty()) {
                sb.append(page.getContent().trim()).append("\n\n");
            }
            sb.append("| 具体索引 | 说明 | 文档 |\n");
            sb.append("|----------|------|------|\n");
            for (CodeStandard standard : pageStandards) {
                String desc = extractIndexDesc(standard.getContent(), standard.getName());
                String fileName = toIndexFileName(standard.getName());
                String relative = "./indexes/" + fileName;
                sb.append("| ")
                        .append(standard.getName())
                        .append(" | ")
                        .append(escapeTableCell(desc))
                        .append(" | [")
                        .append(fileName)
                        .append("](")
                        .append(relative)
                        .append(") |\n");
            }
            sb.append("\n");
            return sb.toString();
        }

        // 原则 / 工具速查 / 禁止 等：正文写在 AGENTS.md
        sb.append("## ").append(page.getName()).append("\n");
        if (page.getContent() != null && !page.getContent().trim().isEmpty()) {
            sb.append("\n").append(page.getContent().trim()).append("\n");
        }
        for (CodeStandard standard : pageStandards) {
            sb.append("\n### ").append(standard.getName()).append("\n\n");
            List<CodeStandardItem> stdItems = itemsByStandard.get(standard.getId());
            if (stdItems == null) {
                continue;
            }
            for (CodeStandardItem item : stdItems) {
                appendItemBody(sb, item);
            }
        }
        sb.append("\n");
        return sb.toString();
    }

    private String buildIndexFileMarkdown(CodeStandard standard, List<CodeStandardItem> items) {
        StringBuilder sb = new StringBuilder();
        sb.append("# 具体索引(").append(standard.getName()).append(")\n\n");
        String desc = extractIndexDesc(standard.getContent(), standard.getName());
        if (desc != null && !desc.isEmpty() && !desc.equals(standard.getName())) {
            sb.append("> ").append(desc).append("\n\n");
        }
        if (items != null) {
            for (CodeStandardItem item : items) {
                appendItemBody(sb, item);
            }
        }
        return sb.toString();
    }

    private void appendItemBody(StringBuilder sb, CodeStandardItem item) {
        String name = item.getName() == null ? "" : item.getName().trim();
        String content = item.getContent() == null ? "" : item.getContent();
        if ("索引项".equals(name)) {
            // 原则/工具速查/禁止 下的正文
            appendPlainOrTableOrCode(sb, content);
            sb.append("\n");
            return;
        }
        if ("索引项(格式)".equals(name)) {
            sb.append("**索引项(格式)**\n");
            sb.append("```java\n");
            sb.append(content);
            if (!content.endsWith("\n")) {
                sb.append('\n');
            }
            sb.append("```\n\n");
            return;
        }
        sb.append("**").append(name).append("**  \n");
        sb.append(content.trim()).append("\n\n");
    }

    private void appendPlainOrTableOrCode(StringBuilder sb, String content) {
        String trimmed = content.trim();
        if (trimmed.contains(" | ") && trimmed.contains("\n")) {
            sb.append("| 场景 | 用法 |\n|------|------|\n");
            String[] lines = trimmed.split("\n");
            for (String line : lines) {
                int idx = line.indexOf(" | ");
                if (idx > 0) {
                    sb.append("| ")
                            .append(line.substring(0, idx).trim())
                            .append(" | `")
                            .append(line.substring(idx + 3).trim())
                            .append("` |\n");
                } else if (!line.trim().isEmpty()) {
                    sb.append("| ").append(line.trim()).append(" |  |\n");
                }
            }
            sb.append("\n");
            return;
        }
        // 编号列表保留原文；多行非编号则按无序列表输出
        if (trimmed.matches("(?s)^\\d+\\..*")) {
            sb.append(trimmed).append("\n\n");
            return;
        }
        String[] lines = trimmed.split("\n");
        if (lines.length > 1) {
            for (String line : lines) {
                String t = line.trim();
                if (t.isEmpty()) {
                    continue;
                }
                if (t.startsWith("- ")) {
                    sb.append(t).append('\n');
                } else {
                    sb.append("- ").append(t).append('\n');
                }
            }
            sb.append('\n');
            return;
        }
        sb.append(trimmed).append("\n\n");
    }

    private Map<Integer, List<CodeStandard>> groupStandardsByPage(List<CodeStandard> standards) {
        Map<Integer, List<CodeStandard>> map = new HashMap<Integer, List<CodeStandard>>();
        for (CodeStandard standard : standards) {
            Integer pageId = standard.getAgentPageConfigId();
            List<CodeStandard> list = map.get(pageId);
            if (list == null) {
                list = new ArrayList<CodeStandard>();
                map.put(pageId, list);
            }
            list.add(standard);
        }
        for (List<CodeStandard> list : map.values()) {
            Collections.sort(list, new Comparator<CodeStandard>() {
                @Override
                public int compare(CodeStandard a, CodeStandard b) {
                    int c = Integer.compare(
                            a.getSortOrder() == null ? 0 : a.getSortOrder(),
                            b.getSortOrder() == null ? 0 : b.getSortOrder());
                    if (c != 0) {
                        return c;
                    }
                    return Integer.compare(a.getId(), b.getId());
                }
            });
        }
        return map;
    }

    private Map<Integer, List<CodeStandardItem>> groupItemsByStandard(List<CodeStandardItem> items) {
        Map<Integer, List<CodeStandardItem>> map = new HashMap<Integer, List<CodeStandardItem>>();
        for (CodeStandardItem item : items) {
            Integer stdId = item.getCodeStandardId();
            List<CodeStandardItem> list = map.get(stdId);
            if (list == null) {
                list = new ArrayList<CodeStandardItem>();
                map.put(stdId, list);
            }
            list.add(item);
        }
        return map;
    }

    private String extractIndexDesc(String content, String name) {
        if (content == null || content.trim().isEmpty()) {
            return "";
        }
        String text = content.trim();
        int dot = text.indexOf('·');
        if (dot >= 0 && dot + 1 < text.length()) {
            return text.substring(dot + 1).trim();
        }
        String prefix = "具体索引(" + name + ")";
        if (text.startsWith(prefix)) {
            return text.substring(prefix.length()).replaceFirst("^[\\s·]+", "").trim();
        }
        return text;
    }

    private String toIndexFileName(String name) {
        String safe = name == null ? "index" : name.trim();
        safe = safe.replace('\\', '_')
                .replace('/', '_')
                .replace(':', '_')
                .replace('*', '_')
                .replace('?', '_')
                .replace('"', '_')
                .replace('<', '_')
                .replace('>', '_')
                .replace('|', '_');
        return safe + ".md";
    }

    private String escapeTableCell(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("|", "\\|").replace("\n", " ");
    }

    private Path resolveExportDir() {
        String configured = appProperties.getAgents() == null
                ? null
                : appProperties.getAgents().getExportDir();
        if (configured == null || configured.trim().isEmpty()) {
            configured = "docs/agents";
        }
        Path path = Paths.get(configured.trim());
        if (path.isAbsolute()) {
            return path;
        }
        Path cwd = Paths.get("").toAbsolutePath().normalize();
        if ("backend".equalsIgnoreCase(String.valueOf(cwd.getFileName()))) {
            return cwd.getParent().resolve(path).normalize();
        }
        return cwd.resolve(path).normalize();
    }
}
