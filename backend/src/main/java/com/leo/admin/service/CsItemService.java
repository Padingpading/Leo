package com.leo.admin.service;

import com.leo.admin.common.PageData;
import com.leo.admin.dto.cs.CsItemCreateRequest;
import com.leo.admin.dto.cs.CsItemOut;
import com.leo.admin.dto.cs.CsItemStatsOut;
import com.leo.admin.dto.cs.CsItemUpdateRequest;
import com.leo.admin.entity.CsItem;
import com.leo.admin.exception.NotFoundException;
import com.leo.admin.repository.CsItemRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import javax.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class CsItemService {

    private static final BigDecimal STEAM_NET_RATE = new BigDecimal("0.85");

    @Autowired
    private CsItemRepository csItemRepository;

    @Transactional(readOnly = true)
    public CsItemOut getItem(Integer itemId) {
        return toOut(findItem(itemId));
    }

    @Transactional(readOnly = true)
    public PageData<CsItemOut> listItems(String keyword, String category, String sortBy, String sortOrder, Integer page, Integer pageSize) {
        List<CsItemOut> all = csItemRepository.findAll(buildSpec(keyword, category)).stream()
                .map(this::toOut)
                .collect(Collectors.toList());

        Comparator<CsItemOut> comparator = buildComparator(sortBy, sortOrder);
        all.sort(comparator);

        int safePage = Objects.nonNull(page) && page > 0 ? page : 1;
        int safeSize = Objects.nonNull(pageSize) && pageSize > 0 ? pageSize : 20;
        int from = Math.min((safePage - 1) * safeSize, all.size());
        int to = Math.min(from + safeSize, all.size());
        return new PageData<>(all.subList(from, to), all.size(), safePage, safeSize);
    }

    @Transactional(readOnly = true)
    public CsItemStatsOut getStats(String keyword, String category) {
        List<CsItemOut> all = csItemRepository.findAll(buildSpec(keyword, category)).stream()
                .map(this::toOut)
                .collect(Collectors.toList());

        int totalQuantity = all.stream().mapToInt(item -> Objects.nonNull(item.getQuantity()) ? item.getQuantity() : 0).sum();
        BigDecimal totalBuffAsk = sumDecimal(all.stream().map(CsItemOut::getBuffAskTotal).collect(Collectors.toList()));
        BigDecimal totalBuffBid = sumDecimal(all.stream().map(CsItemOut::getBuffBidTotal).collect(Collectors.toList()));
        BigDecimal totalYoupin = sumDecimal(all.stream().map(CsItemOut::getYoupinTotal).collect(Collectors.toList()));
        BigDecimal totalSteam = sumDecimal(all.stream().map(CsItemOut::getSteamTotal).collect(Collectors.toList()));
        BigDecimal totalCost = sumDecimal(all.stream().map(CsItemOut::getCostTotal).collect(Collectors.toList()));
        BigDecimal totalSteamNet = totalSteam.multiply(STEAM_NET_RATE).setScale(2, RoundingMode.HALF_UP);
        LocalDateTime lastSyncedAt = all.stream()
                .map(CsItemOut::getPriceSyncedAt)
                .filter(Objects::nonNull)
                .max(LocalDateTime::compareTo)
                .orElse(null);

        Map<String, List<CsItemOut>> byCategory = all.stream()
                .collect(Collectors.groupingBy(item -> StringUtils.hasText(item.getCategory()) ? item.getCategory() : "其他"));
        List<CsItemStatsOut.CategoryStat> categoryStats = byCategory.entrySet().stream()
                .map(entry -> CsItemStatsOut.CategoryStat.builder()
                        .category(entry.getKey())
                        .itemTypes(entry.getValue().size())
                        .quantity(entry.getValue().stream().mapToInt(i -> Objects.nonNull(i.getQuantity()) ? i.getQuantity() : 0).sum())
                        .buffAskTotal(sumDecimal(entry.getValue().stream().map(CsItemOut::getBuffAskTotal).collect(Collectors.toList())))
                        .youpinTotal(sumDecimal(entry.getValue().stream().map(CsItemOut::getYoupinTotal).collect(Collectors.toList())))
                        .steamTotal(sumDecimal(entry.getValue().stream().map(CsItemOut::getSteamTotal).collect(Collectors.toList())))
                        .build())
                .sorted(Comparator.comparing(CsItemStatsOut.CategoryStat::getSteamTotal).reversed())
                .collect(Collectors.toList());

        return CsItemStatsOut.builder()
                .itemTypes(all.size())
                .totalQuantity(totalQuantity)
                .totalBuffAsk(totalBuffAsk)
                .totalBuffBid(totalBuffBid)
                .totalYoupin(totalYoupin)
                .totalSteam(totalSteam)
                .totalSteamNet(totalSteamNet)
                .totalCost(totalCost)
                .lastSyncedAt(lastSyncedAt)
                .categoryStats(categoryStats)
                .build();
    }

    @Transactional
    public CsItemOut createItem(CsItemCreateRequest request) {
        CsItem item = new CsItem();
        item.setName(request.getName());
        item.setMarketHashName(request.getMarketHashName());
        item.setCategory(request.getCategory());
        item.setWear(request.getWear());
        item.setImageUrl(request.getImageUrl());
        item.setQuantity(Objects.nonNull(request.getQuantity()) ? request.getQuantity() : 0);
        item.setBuffAskPrice(request.getBuffAskPrice());
        item.setBuffBidPrice(request.getBuffBidPrice());
        item.setYoupinPrice(request.getYoupinPrice());
        item.setSteamPrice(request.getSteamPrice());
        item.setCostPrice(request.getCostPrice());
        item.setRemark(request.getRemark());
        return toOut(csItemRepository.save(item));
    }

    @Transactional
    public CsItemOut updateItem(Integer itemId, CsItemUpdateRequest request) {
        CsItem item = findItem(itemId);
        if (Objects.nonNull(request.getName())) {
            item.setName(request.getName());
        }
        if (Objects.nonNull(request.getMarketHashName())) {
            item.setMarketHashName(request.getMarketHashName());
        }
        if (Objects.nonNull(request.getCategory())) {
            item.setCategory(request.getCategory());
        }
        if (Objects.nonNull(request.getWear())) {
            item.setWear(request.getWear());
        }
        if (Objects.nonNull(request.getImageUrl())) {
            item.setImageUrl(request.getImageUrl());
        }
        if (Objects.nonNull(request.getQuantity())) {
            item.setQuantity(request.getQuantity());
        }
        if (Objects.nonNull(request.getBuffAskPrice())) {
            item.setBuffAskPrice(request.getBuffAskPrice());
        }
        if (Objects.nonNull(request.getBuffBidPrice())) {
            item.setBuffBidPrice(request.getBuffBidPrice());
        }
        if (Objects.nonNull(request.getYoupinPrice())) {
            item.setYoupinPrice(request.getYoupinPrice());
        }
        if (Objects.nonNull(request.getSteamPrice())) {
            item.setSteamPrice(request.getSteamPrice());
        }
        if (Objects.nonNull(request.getCostPrice())) {
            item.setCostPrice(request.getCostPrice());
        }
        if (Objects.nonNull(request.getRemark())) {
            item.setRemark(request.getRemark());
        }
        return toOut(csItemRepository.save(item));
    }

    @Transactional
    public void deleteItem(Integer itemId) {
        CsItem item = findItem(itemId);
        csItemRepository.delete(item);
    }

    private Specification<CsItem> buildSpec(String keyword, String category) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(keyword)) {
                String like = "%" + keyword + "%";
                predicates.add(cb.or(
                        cb.like(root.get("name"), like),
                        cb.like(root.get("marketHashName"), like),
                        cb.like(root.get("remark"), like)
                ));
            }
            if (StringUtils.hasText(category)) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private Comparator<CsItemOut> buildComparator(String sortBy, String sortOrder) {
        boolean asc = "asc".equalsIgnoreCase(sortOrder);
        Comparator<BigDecimal> decCmp = Comparator.nullsLast(asc ? BigDecimal::compareTo : Comparator.reverseOrder());
        Comparator<Integer> intCmp = Comparator.nullsLast(asc ? Integer::compareTo : Comparator.reverseOrder());
        Comparator<LocalDateTime> dateCmp = Comparator.nullsLast(asc ? LocalDateTime::compareTo : Comparator.reverseOrder());

        String field = StringUtils.hasText(sortBy) ? sortBy : "steam_total";
        Comparator<CsItemOut> primary;
        if ("buff_ask_total".equals(field)) {
            primary = Comparator.comparing(CsItemOut::getBuffAskTotal, decCmp);
        } else if ("buff_ask_price".equals(field)) {
            primary = Comparator.comparing(CsItemOut::getBuffAskPrice, decCmp);
        } else if ("youpin_total".equals(field)) {
            primary = Comparator.comparing(CsItemOut::getYoupinTotal, decCmp);
        } else if ("youpin_price".equals(field)) {
            primary = Comparator.comparing(CsItemOut::getYoupinPrice, decCmp);
        } else if ("steam_price".equals(field)) {
            primary = Comparator.comparing(CsItemOut::getSteamPrice, decCmp);
        } else if ("quantity".equals(field)) {
            primary = Comparator.comparing(CsItemOut::getQuantity, intCmp);
        } else if ("updated_at".equals(field)) {
            primary = Comparator.comparing(CsItemOut::getUpdatedAt, dateCmp);
        } else {
            primary = Comparator.comparing(CsItemOut::getSteamTotal, decCmp);
        }
        return primary.thenComparing(CsItemOut::getQuantity, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(CsItemOut::getId, Comparator.nullsLast(Comparator.reverseOrder()));
    }

    private CsItem findItem(Integer itemId) {
        return csItemRepository.findById(itemId)
                .orElseThrow(() -> new NotFoundException("CS item not found"));
    }

    private CsItemOut toOut(CsItem item) {
        BigDecimal qty = BigDecimal.valueOf(Objects.nonNull(item.getQuantity()) ? item.getQuantity() : 0);
        return CsItemOut.builder()
                .id(item.getId())
                .name(item.getName())
                .marketHashName(item.getMarketHashName())
                .category(item.getCategory())
                .wear(item.getWear())
                .imageUrl(item.getImageUrl())
                .quantity(item.getQuantity())
                .buffAskPrice(item.getBuffAskPrice())
                .buffBidPrice(item.getBuffBidPrice())
                .youpinPrice(item.getYoupinPrice())
                .steamPrice(item.getSteamPrice())
                .costPrice(item.getCostPrice())
                .buffAskTotal(multiply(item.getBuffAskPrice(), qty))
                .buffBidTotal(multiply(item.getBuffBidPrice(), qty))
                .youpinTotal(multiply(item.getYoupinPrice(), qty))
                .steamTotal(multiply(item.getSteamPrice(), qty))
                .costTotal(multiply(item.getCostPrice(), qty))
                .remark(item.getRemark())
                .priceSyncedAt(item.getPriceSyncedAt())
                .createdAt(item.getCreatedAt())
                .updatedAt(item.getUpdatedAt())
                .build();
    }

    private BigDecimal multiply(BigDecimal price, BigDecimal qty) {
        if (Objects.isNull(price)) {
            return null;
        }
        return price.multiply(qty).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal sumDecimal(List<BigDecimal> values) {
        return values.stream()
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }
}
