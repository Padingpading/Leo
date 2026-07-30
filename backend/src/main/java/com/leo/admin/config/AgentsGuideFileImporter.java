package com.leo.admin.config;

import com.leo.admin.entity.AgentPageConfig;
import com.leo.admin.entity.CodeStandard;
import com.leo.admin.entity.CodeStandardItem;
import com.leo.admin.exception.BadRequestException;
import com.leo.admin.repository.AgentPageConfigRepository;
import com.leo.admin.repository.CodeStandardItemRepository;
import com.leo.admin.repository.CodeStandardRepository;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 从本地 AGENTS.md（默认 d:\wanma\rpatask\AGENTS.md）解析并导入三张表。
 * ## → 页面配置；### → 规范配置；**原则/工具速查/禁止/索引项** → 配置项。
 */
@Component
@RequiredArgsConstructor
public class AgentsGuideFileImporter {

    private static final Pattern H2 = Pattern.compile("^##\\s+(.+)$");
    private static final Pattern H3 = Pattern.compile("^###\\s+(.+)$");
    private static final Pattern CONCRETE = Pattern.compile("^具体索引\\((.+)\\)$");
    private static final Pattern BOLD_ITEM = Pattern.compile("^\\*\\*(.+?)\\*\\*\\s*$");
    private static final Pattern TABLE_ROW = Pattern.compile("^\\|\\s*(.+?)\\s*\\|\\s*(.+?)\\s*\\|\\s*$");

    private final AgentPageConfigRepository agentPageConfigRepository;
    private final CodeStandardRepository codeStandardRepository;
    private final CodeStandardItemRepository codeStandardItemRepository;
    private final AppProperties appProperties;

    @Transactional
    public int importFromConfiguredPath() {
        return importFromPath(resolveImportPath());
    }

    @Transactional
    public int importFromPath(Path path) {
        if (path == null || !Files.isRegularFile(path)) {
            throw new BadRequestException("AGENTS.md not found: " + path);
        }
        String text;
        try {
            text = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new BadRequestException("Failed to read AGENTS.md: " + e.getMessage());
        }
        return importMarkdown(text);
    }

    @Transactional
    public int importMarkdown(String markdown) {
        codeStandardItemRepository.deleteAllInBatch();
        codeStandardRepository.deleteAllInBatch();
        agentPageConfigRepository.deleteAllInBatch();

        List<String> lines = splitLines(markdown);
        Map<String, String> indexDescMap = new LinkedHashMap<String, String>();

        int pageOrder = 1;
        int standardOrder = 1;
        int[] itemOrd = new int[]{1};

        Integer currentPageId = null;
        boolean currentPageIsIndex = false;
        Integer currentStandardId = null;
        String currentItemName = null;
        StringBuilder currentItemBody = new StringBuilder();
        boolean inCodeFence = false;

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            String trimmed = line.trim();

            if (trimmed.startsWith("```")) {
                inCodeFence = !inCodeFence;
                if (currentItemName != null) {
                    currentItemBody.append(line).append('\n');
                }
                continue;
            }
            if (inCodeFence) {
                if (currentItemName != null) {
                    currentItemBody.append(line).append('\n');
                }
                continue;
            }

            Matcher h2 = H2.matcher(trimmed);
            if (h2.matches()) {
                flushItem(currentStandardId, currentItemName, currentItemBody, itemOrd);
                currentItemName = null;
                currentStandardId = null;

                String name = h2.group(1).trim();
                currentPageIsIndex = "索引".equals(name);
                currentPageId = saveAgent(pageOrder++, name, "", currentPageIsIndex);

                if (currentPageIsIndex) {
                    int j = i + 1;
                    while (j < lines.size()) {
                        String t = lines.get(j).trim();
                        if (t.startsWith("###") || t.startsWith("##") || t.equals("---")) {
                            break;
                        }
                        Matcher row = TABLE_ROW.matcher(t);
                        if (row.matches()) {
                            String c1 = row.group(1).trim();
                            String c2 = row.group(2).trim();
                            if (!"具体索引".equals(c1) && !c1.matches("^-+$")) {
                                indexDescMap.put(c1, c2);
                            }
                        }
                        j++;
                    }
                }
                continue;
            }

            Matcher h3 = H3.matcher(trimmed);
            if (h3.matches()) {
                flushItem(currentStandardId, currentItemName, currentItemBody, itemOrd);
                currentItemName = null;

                String title = h3.group(1).trim();
                Matcher concrete = CONCRETE.matcher(title);
                if (concrete.matches()) {
                    String indexName = concrete.group(1).trim();
                    String desc = indexDescMap.containsKey(indexName)
                            ? indexDescMap.get(indexName)
                            : findDescLoose(indexDescMap, indexName);
                    Integer pageId = currentPageId;
                    if (!currentPageIsIndex) {
                        pageId = findPageIdByName("索引");
                        if (pageId == null) {
                            pageId = saveAgent(pageOrder++, "索引", "", true);
                        }
                        currentPageIsIndex = true;
                        currentPageId = pageId;
                    }
                    String content = "具体索引(" + indexName + ")"
                            + (desc == null || desc.isEmpty() ? "" : " · " + desc);
                    currentStandardId = saveStandard(standardOrder++, indexName, content, pageId);
                } else {
                    if (currentPageId == null) {
                        currentPageId = saveAgent(pageOrder++, title, "", false);
                        currentPageIsIndex = false;
                    }
                    currentStandardId = saveStandard(
                            standardOrder++,
                            title,
                            "### " + title,
                            currentPageId
                    );
                    currentItemName = "索引项";
                    currentItemBody.setLength(0);
                }
                continue;
            }

            Matcher bold = BOLD_ITEM.matcher(trimmed);
            if (bold.matches() && currentStandardId != null && currentPageIsIndex) {
                String label = bold.group(1).trim();
                if (isIndexItemLabel(label)) {
                    flushItem(currentStandardId, currentItemName, currentItemBody, itemOrd);
                    currentItemName = label;
                    currentItemBody.setLength(0);
                    continue;
                }
            }

            if (currentItemName != null) {
                if ("---".equals(trimmed)) {
                    flushItem(currentStandardId, currentItemName, currentItemBody, itemOrd);
                    currentItemName = null;
                    continue;
                }
                if (currentItemBody.length() == 0 && trimmed.isEmpty()) {
                    continue;
                }
                currentItemBody.append(line).append('\n');
            }
        }
        flushItem(currentStandardId, currentItemName, currentItemBody, itemOrd);

        return (int) (agentPageConfigRepository.count()
                + codeStandardRepository.count()
                + codeStandardItemRepository.count());
    }

    private boolean isIndexItemLabel(String label) {
        return "原则".equals(label)
                || "工具速查".equals(label)
                || "禁止".equals(label)
                || "索引项(格式)".equals(label)
                || "索引项".equals(label);
    }

    private void flushItem(
            Integer standardId,
            String itemName,
            StringBuilder body,
            int[] itemOrd
    ) {
        if (standardId == null || itemName == null) {
            return;
        }
        String content = stripItemContent(itemName, body.toString());
        if (content.trim().isEmpty()) {
            body.setLength(0);
            return;
        }
        saveItem(standardId, itemName, content, itemOrd[0]++);
        body.setLength(0);
    }

    private String stripItemContent(String itemName, String raw) {
        String text = raw == null ? "" : raw.trim();
        if ("索引项(格式)".equals(itemName)) {
            // remove surrounding ```java fences if present, keep code only for storage consistency
            if (text.startsWith("```")) {
                int firstNl = text.indexOf('\n');
                if (firstNl > 0) {
                    text = text.substring(firstNl + 1);
                }
                if (text.endsWith("```")) {
                    text = text.substring(0, text.length() - 3).trim();
                }
            }
            return text;
        }
        // 工具速查 table under 原则页：convert md table to "a | b" lines for storage compactness
        if ("索引项".equals(itemName) && text.contains("| 场景 |")) {
            return markdownTableToPipes(text);
        }
        if ("索引项".equals(itemName) && text.startsWith("- ")) {
            return markdownBulletsToLines(text);
        }
        // strip trailing ---
        if (text.endsWith("---")) {
            text = text.substring(0, text.length() - 3).trim();
        }
        return text;
    }

    private String markdownTableToPipes(String text) {
        StringBuilder sb = new StringBuilder();
        String[] lines = text.split("\n");
        for (String line : lines) {
            String t = line.trim();
            Matcher row = TABLE_ROW.matcher(t);
            if (!row.matches()) {
                continue;
            }
            String c1 = row.group(1).trim();
            String c2 = row.group(2).trim();
            if ("场景".equals(c1) || c1.matches("^-+$") || c1.contains("---")) {
                continue;
            }
            // unwrap `code`
            if (c2.startsWith("`") && c2.endsWith("`") && c2.length() >= 2) {
                c2 = c2.substring(1, c2.length() - 1);
            }
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(c1).append(" | ").append(c2);
        }
        return sb.length() > 0 ? sb.toString() : text;
    }

    private String markdownBulletsToLines(String text) {
        StringBuilder sb = new StringBuilder();
        String[] lines = text.split("\n");
        for (String line : lines) {
            String t = line.trim();
            if (t.startsWith("- ")) {
                t = t.substring(2).trim();
            }
            if (t.isEmpty()) {
                continue;
            }
            // unwrap inline `code` markers lightly
            t = t.replace("`", "");
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(t);
        }
        return sb.length() > 0 ? sb.toString() : text;
    }

    private String findDescLoose(Map<String, String> map, String name) {
        if (map.containsKey(name)) {
            return map.get(name);
        }
        // 数据模型与Mapper vs 数据模型与 Mapper
        String compact = name.replace(" ", "");
        for (Map.Entry<String, String> e : map.entrySet()) {
            if (e.getKey().replace(" ", "").equals(compact)) {
                return e.getValue();
            }
        }
        return "";
    }

    private Integer findPageIdByName(String name) {
        List<AgentPageConfig> all = agentPageConfigRepository.findAll();
        for (AgentPageConfig page : all) {
            if (name.equals(page.getName())) {
                return page.getId();
            }
        }
        return null;
    }

    private Path resolveImportPath() {
        String configured = appProperties.getAgents() == null
                ? null
                : appProperties.getAgents().getImportPath();
        if (configured == null || configured.trim().isEmpty()) {
            configured = "D:/wanma/rpatask/AGENTS.md";
        }
        return Paths.get(configured.trim());
    }

    private List<String> splitLines(String text) {
        String normalized = text.replace("\r\n", "\n").replace('\r', '\n');
        String[] arr = normalized.split("\n", -1);
        List<String> list = new ArrayList<String>(arr.length);
        for (String s : arr) {
            list.add(s);
        }
        return list;
    }

    private void saveItem(Integer codeStandardId, String name, String content, int sortOrder) {
        CodeStandardItem item = new CodeStandardItem();
        item.setName(name);
        item.setContent(content);
        item.setSortOrder(sortOrder);
        item.setCodeStandardId(codeStandardId);
        codeStandardItemRepository.save(item);
    }

    private Integer saveStandard(int order, String name, String content, Integer agentPageConfigId) {
        CodeStandard entity = new CodeStandard();
        entity.setName(name);
        entity.setContent(content);
        entity.setSortOrder(order);
        entity.setAgentPageConfigId(agentPageConfigId);
        return codeStandardRepository.save(entity).getId();
    }

    private Integer saveAgent(int order, String name, String content, boolean linkIndex) {
        AgentPageConfig entity = new AgentPageConfig();
        entity.setName(name);
        entity.setContent(content == null ? "" : content);
        entity.setSortOrder(order);
        entity.setLinkIndex(linkIndex);
        return agentPageConfigRepository.save(entity).getId();
    }
}
