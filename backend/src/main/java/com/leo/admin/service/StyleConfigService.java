package com.leo.admin.service;

import com.leo.admin.common.PageData;
import com.leo.admin.config.AgentsGuideImporter;
import com.leo.admin.dto.style.StyleConfigCreateRequest;
import com.leo.admin.dto.style.StyleConfigOut;
import com.leo.admin.dto.style.StyleConfigUpdateRequest;
import com.leo.admin.entity.AgentPageConfig;
import com.leo.admin.entity.CodeStandard;
import com.leo.admin.entity.CodeStandardItem;
import com.leo.admin.exception.BadRequestException;
import com.leo.admin.exception.NotFoundException;
import com.leo.admin.repository.AgentPageConfigRepository;
import com.leo.admin.repository.CodeStandardItemRepository;
import com.leo.admin.repository.CodeStandardRepository;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class StyleConfigService {

    public static final String CATEGORY_AGENT_PAGE = "AGENT_PAGE";
    public static final String CATEGORY_CODE_STANDARD = "CODE_STANDARD";
    public static final String CATEGORY_CODE_STANDARD_ITEM = "CODE_STANDARD_ITEM";

    private static final Set<String> VALID_CATEGORIES = new HashSet<String>(Arrays.asList(
            CATEGORY_AGENT_PAGE,
            CATEGORY_CODE_STANDARD,
            CATEGORY_CODE_STANDARD_ITEM
    ));

    private final AgentPageConfigRepository agentPageConfigRepository;
    private final CodeStandardRepository codeStandardRepository;
    private final CodeStandardItemRepository codeStandardItemRepository;
    private final AgentsGuideImporter agentsGuideImporter;

    @Transactional(readOnly = true)
    public PageData<StyleConfigOut> list(
            String category,
            String keyword,
            Integer codeStandardId,
            Integer agentPageConfigId,
            int page,
            int pageSize
    ) {
        validateCategory(category);
        String cat = category.trim();
        if (CATEGORY_AGENT_PAGE.equals(cat)) {
            return listAgentPages(keyword, page, pageSize);
        }
        if (CATEGORY_CODE_STANDARD.equals(cat)) {
            return listCodeStandards(keyword, agentPageConfigId, page, pageSize);
        }
        return listCodeStandardItems(keyword, codeStandardId, page, pageSize);
    }

    @Transactional
    public StyleConfigOut create(StyleConfigCreateRequest request) {
        validateCategory(request.getCategory());
        String cat = request.getCategory().trim();
        if (CATEGORY_AGENT_PAGE.equals(cat)) {
            AgentPageConfig entity = new AgentPageConfig();
            entity.setName(request.getName().trim());
            entity.setContent(normalizeOptionalContent(request.getContent()));
            entity.setSortOrder(request.getSortOrder() == null ? 0 : request.getSortOrder());
            entity.setLinkIndex(request.getLinkIndex() == null ? true : request.getLinkIndex());
            return toAgentOut(agentPageConfigRepository.save(entity));
        }
        requireNonBlank(request.getContent() == null ? "" : request.getContent(), "content");
        if (CATEGORY_CODE_STANDARD.equals(cat)) {
            if (request.getAgentPageConfigId() == null) {
                throw new BadRequestException("agent_page_config_id is required for CODE_STANDARD");
            }
            validateAgentPageConfig(request.getAgentPageConfigId());
            CodeStandard entity = new CodeStandard();
            entity.setName(request.getName().trim());
            entity.setContent(request.getContent());
            entity.setSortOrder(request.getSortOrder() == null ? 0 : request.getSortOrder());
            entity.setAgentPageConfigId(request.getAgentPageConfigId());
            return toStandardOut(codeStandardRepository.save(entity), loadAgentPageNameMap());
        }
        if (request.getCodeStandardId() == null) {
            throw new BadRequestException("code_standard_id is required for CODE_STANDARD_ITEM");
        }
        validateCodeStandard(request.getCodeStandardId());
        CodeStandardItem entity = new CodeStandardItem();
        entity.setName(request.getName().trim());
        entity.setContent(request.getContent());
        entity.setSortOrder(request.getSortOrder() == null ? 0 : request.getSortOrder());
        entity.setCodeStandardId(request.getCodeStandardId());
        return toItemOut(codeStandardItemRepository.save(entity), loadCodeStandardNameMap());
    }

    @Transactional
    public StyleConfigOut update(Integer id, String category, StyleConfigUpdateRequest request) {
        validateCategory(category);
        String cat = category.trim();
        if (CATEGORY_AGENT_PAGE.equals(cat)) {
            AgentPageConfig entity = agentPageConfigRepository.findById(id)
                    .orElseThrow(() -> new NotFoundException("Agent page config not found"));
            applyNameContentSort(request, entity);
            if (request.getLinkIndex() != null) {
                entity.setLinkIndex(request.getLinkIndex());
            }
            return toAgentOut(agentPageConfigRepository.save(entity));
        }
        if (CATEGORY_CODE_STANDARD.equals(cat)) {
            CodeStandard entity = codeStandardRepository.findById(id)
                    .orElseThrow(() -> new NotFoundException("Code standard not found"));
            applyNameContentSort(request, entity);
            if (request.getAgentPageConfigId() != null) {
                validateAgentPageConfig(request.getAgentPageConfigId());
                entity.setAgentPageConfigId(request.getAgentPageConfigId());
            }
            return toStandardOut(codeStandardRepository.save(entity), loadAgentPageNameMap());
        }
        CodeStandardItem entity = codeStandardItemRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Code standard item not found"));
        applyNameContentSort(request, entity);
        if (request.getCodeStandardId() != null) {
            validateCodeStandard(request.getCodeStandardId());
            entity.setCodeStandardId(request.getCodeStandardId());
        }
        return toItemOut(codeStandardItemRepository.save(entity), loadCodeStandardNameMap());
    }

    @Transactional
    public void delete(Integer id, String category) {
        validateCategory(category);
        String cat = category.trim();
        if (CATEGORY_AGENT_PAGE.equals(cat)) {
            AgentPageConfig entity = agentPageConfigRepository.findById(id)
                    .orElseThrow(() -> new NotFoundException("Agent page config not found"));
            agentPageConfigRepository.delete(entity);
            return;
        }
        if (CATEGORY_CODE_STANDARD.equals(cat)) {
            CodeStandard entity = codeStandardRepository.findById(id)
                    .orElseThrow(() -> new NotFoundException("Code standard not found"));
            codeStandardRepository.delete(entity);
            return;
        }
        CodeStandardItem entity = codeStandardItemRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Code standard item not found"));
        codeStandardItemRepository.delete(entity);
    }

    @Transactional
    public void seedIfEmpty() {
        boolean empty = agentPageConfigRepository.count() == 0
                && codeStandardRepository.count() == 0
                && codeStandardItemRepository.count() == 0;
        if (empty || hasUnlinkedItems()) {
            agentsGuideImporter.reimport();
        }
    }

    /** 配置项缺少规范关联时强制重导 */
    private boolean hasUnlinkedItems() {
        for (CodeStandardItem item : codeStandardItemRepository.findAll()) {
            if (item.getCodeStandardId() == null) {
                return true;
            }
        }
        return false;
    }

    @Transactional
    public int reimportAgentsGuide() {
        return agentsGuideImporter.reimport();
    }

    private PageData<StyleConfigOut> listAgentPages(String keyword, int page, int pageSize) {
        Page<AgentPageConfig> result = agentPageConfigRepository.findAll(
                keywordSpec(keyword),
                PageRequest.of(page - 1, pageSize, Sort.by(Sort.Direction.ASC, "sortOrder", "id"))
        );
        List<StyleConfigOut> items = new ArrayList<StyleConfigOut>();
        for (AgentPageConfig item : result.getContent()) {
            items.add(toAgentOut(item));
        }
        return new PageData<StyleConfigOut>(items, result.getTotalElements(), page, pageSize);
    }

    private PageData<StyleConfigOut> listCodeStandards(
            String keyword,
            Integer agentPageConfigId,
            int page,
            int pageSize
    ) {
        Specification<CodeStandard> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<Predicate>();
            if (agentPageConfigId != null) {
                predicates.add(cb.equal(root.get("agentPageConfigId"), agentPageConfigId));
            }
            if (keyword != null && !keyword.trim().isEmpty()) {
                String like = "%" + keyword.trim() + "%";
                predicates.add(cb.or(
                        cb.like(root.get("name"), like),
                        cb.like(root.get("content"), like)
                ));
            }
            if (predicates.isEmpty()) {
                return cb.conjunction();
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<CodeStandard> result = codeStandardRepository.findAll(
                spec,
                PageRequest.of(page - 1, pageSize, Sort.by(Sort.Direction.ASC, "sortOrder", "id"))
        );
        Map<Integer, String> agentNameMap = loadAgentPageNameMap();
        List<StyleConfigOut> items = new ArrayList<StyleConfigOut>();
        for (CodeStandard item : result.getContent()) {
            items.add(toStandardOut(item, agentNameMap));
        }
        return new PageData<StyleConfigOut>(items, result.getTotalElements(), page, pageSize);
    }

    private PageData<StyleConfigOut> listCodeStandardItems(
            String keyword,
            Integer codeStandardId,
            int page,
            int pageSize
    ) {
        Specification<CodeStandardItem> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<Predicate>();
            if (codeStandardId != null) {
                predicates.add(cb.equal(root.get("codeStandardId"), codeStandardId));
            }
            if (keyword != null && !keyword.trim().isEmpty()) {
                String like = "%" + keyword.trim() + "%";
                predicates.add(cb.or(
                        cb.like(root.get("name"), like),
                        cb.like(root.get("content"), like)
                ));
            }
            if (predicates.isEmpty()) {
                return cb.conjunction();
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<CodeStandardItem> result = codeStandardItemRepository.findAll(
                spec,
                PageRequest.of(page - 1, pageSize, Sort.by(Sort.Direction.ASC, "sortOrder", "id"))
        );
        Map<Integer, String> standardNameMap = loadCodeStandardNameMap();
        List<StyleConfigOut> items = new ArrayList<StyleConfigOut>();
        for (CodeStandardItem item : result.getContent()) {
            items.add(toItemOut(item, standardNameMap));
        }
        return new PageData<StyleConfigOut>(items, result.getTotalElements(), page, pageSize);
    }

    private <T> Specification<T> keywordSpec(String keyword) {
        return (root, query, cb) -> {
            if (keyword == null || keyword.trim().isEmpty()) {
                return cb.conjunction();
            }
            String like = "%" + keyword.trim() + "%";
            List<Predicate> predicates = new ArrayList<Predicate>();
            predicates.add(cb.like(root.get("name"), like));
            predicates.add(cb.like(root.get("content"), like));
            return cb.or(predicates.toArray(new Predicate[0]));
        };
    }

    private void applyNameContentSort(StyleConfigUpdateRequest request, AgentPageConfig entity) {
        if (request.getName() != null) {
            requireNonBlank(request.getName(), "name");
            entity.setName(request.getName().trim());
        }
        if (request.getContent() != null) {
            entity.setContent(normalizeOptionalContent(request.getContent()));
        }
        if (request.getSortOrder() != null) {
            entity.setSortOrder(request.getSortOrder());
        }
    }

    private void applyNameContentSort(StyleConfigUpdateRequest request, CodeStandard entity) {
        if (request.getName() != null) {
            requireNonBlank(request.getName(), "name");
            entity.setName(request.getName().trim());
        }
        if (request.getContent() != null) {
            requireNonBlank(request.getContent(), "content");
            entity.setContent(request.getContent());
        }
        if (request.getSortOrder() != null) {
            entity.setSortOrder(request.getSortOrder());
        }
    }

    private void applyNameContentSort(StyleConfigUpdateRequest request, CodeStandardItem entity) {
        if (request.getName() != null) {
            requireNonBlank(request.getName(), "name");
            entity.setName(request.getName().trim());
        }
        if (request.getContent() != null) {
            requireNonBlank(request.getContent(), "content");
            entity.setContent(request.getContent());
        }
        if (request.getSortOrder() != null) {
            entity.setSortOrder(request.getSortOrder());
        }
    }

    private void requireNonBlank(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new BadRequestException(field + " cannot be blank");
        }
    }

    private String normalizeOptionalContent(String content) {
        return content == null ? "" : content.trim();
    }

    private void validateAgentPageConfig(Integer agentPageConfigId) {
        if (!agentPageConfigRepository.existsById(agentPageConfigId)) {
            throw new NotFoundException("Agent page config not found");
        }
    }

    private void validateCodeStandard(Integer codeStandardId) {
        if (!codeStandardRepository.existsById(codeStandardId)) {
            throw new NotFoundException("Code standard not found");
        }
    }

    private Map<Integer, String> loadAgentPageNameMap() {
        Map<Integer, String> map = new HashMap<Integer, String>();
        for (AgentPageConfig agent : agentPageConfigRepository.findAll()) {
            map.put(agent.getId(), agent.getName());
        }
        return map;
    }

    private Map<Integer, String> loadCodeStandardNameMap() {
        Map<Integer, String> map = new HashMap<Integer, String>();
        for (CodeStandard standard : codeStandardRepository.findAll()) {
            map.put(standard.getId(), standard.getName());
        }
        return map;
    }

    private void validateCategory(String category) {
        if (category == null || !VALID_CATEGORIES.contains(category.trim())) {
            throw new BadRequestException("Invalid category");
        }
    }

    private StyleConfigOut toAgentOut(AgentPageConfig entity) {
        return StyleConfigOut.builder()
                .id(entity.getId())
                .category(CATEGORY_AGENT_PAGE)
                .name(entity.getName())
                .content(entity.getContent())
                .sortOrder(entity.getSortOrder())
                .agentPageConfigId(null)
                .agentPageConfigName(null)
                .codeStandardId(null)
                .codeStandardName(null)
                .linkIndex(Boolean.TRUE.equals(entity.getLinkIndex()))
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    private StyleConfigOut toStandardOut(CodeStandard entity, Map<Integer, String> agentNameMap) {
        String agentName = agentNameMap == null ? null : agentNameMap.get(entity.getAgentPageConfigId());
        return StyleConfigOut.builder()
                .id(entity.getId())
                .category(CATEGORY_CODE_STANDARD)
                .name(entity.getName())
                .content(entity.getContent())
                .sortOrder(entity.getSortOrder())
                .agentPageConfigId(entity.getAgentPageConfigId())
                .agentPageConfigName(agentName)
                .codeStandardId(null)
                .codeStandardName(null)
                .linkIndex(false)
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    private StyleConfigOut toItemOut(CodeStandardItem entity, Map<Integer, String> standardNameMap) {
        String standardName = standardNameMap == null ? null : standardNameMap.get(entity.getCodeStandardId());
        return StyleConfigOut.builder()
                .id(entity.getId())
                .category(CATEGORY_CODE_STANDARD_ITEM)
                .name(entity.getName())
                .content(entity.getContent())
                .sortOrder(entity.getSortOrder())
                .agentPageConfigId(null)
                .agentPageConfigName(null)
                .codeStandardId(entity.getCodeStandardId())
                .codeStandardName(standardName)
                .linkIndex(false)
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
