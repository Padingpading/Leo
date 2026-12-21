package com.leo.admin.service;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.leo.admin.dto.cs.CsPriceSyncResultOut;
import com.leo.admin.entity.CsItem;
import com.leo.admin.repository.CsItemRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.zip.GZIPInputStream;

/**
 * Fetches BUFF163, Youpin, and Steam prices from prices.csgotrader.app and updates cs_items.
 */
@Slf4j
@Service
public class CsItemPriceSyncService {

    private static final String URL_RATES = "https://prices.csgotrader.app/latest/exchange_rates.json";
    private static final String URL_BUFF = "https://prices.csgotrader.app/latest/buff163.json";
    private static final String URL_YOUPIN = "https://prices.csgotrader.app/latest/youpin.json";
    private static final String URL_STEAM = "https://prices.csgotrader.app/latest/steam.json";
    private static final BigDecimal DEFAULT_USD_TO_CNY = new BigDecimal("6.71");
    private static final int CONNECT_TIMEOUT_MS = 15000;
    private static final int READ_TIMEOUT_MS = 45000;

    private final AtomicBoolean running = new AtomicBoolean(false);
    private final JsonFactory jsonFactory = new JsonFactory();

    @Autowired
    private CsItemRepository csItemRepository;

    @Autowired
    private ObjectMapper objectMapper;

    public CsPriceSyncResultOut syncPrices() {
        if (!running.compareAndSet(false, true)) {
            log.warn("[[CsItemPriceSyncService.syncPrices]] skipped because previous sync is still running");
            return CsPriceSyncResultOut.builder()
                    .runningSkipped(Boolean.TRUE)
                    .warnings(new ArrayList<>())
                    .build();
        }
        long start = System.currentTimeMillis();
        List<String> warnings = new ArrayList<>();
        try {
            List<CsItem> items = csItemRepository.findAll();
            if (items.isEmpty()) {
                return CsPriceSyncResultOut.builder()
                        .runningSkipped(Boolean.FALSE)
                        .totalItems(0)
                        .updatedItems(0)
                        .buffHitCount(0)
                        .youpinHitCount(0)
                        .steamHitCount(0)
                        .durationMs(System.currentTimeMillis() - start)
                        .warnings(warnings)
                        .build();
            }

            // Build lookup sets using lower-cased market_hash_name and graffiti prefixes
            Set<String> exactNames = new HashSet<>();
            Set<String> graffitiPrefixes = new HashSet<>();
            for (CsItem item : items) {
                if (StringUtils.hasText(item.getMarketHashName())) {
                    String lower = item.getMarketHashName().toLowerCase();
                    exactNames.add(lower);
                    if (lower.startsWith("sealed graffiti | ")) {
                        graffitiPrefixes.add(lower + " (");
                    }
                }
            }

            // 1. Exchange rate USD -> CNY
            BigDecimal usdToCny = fetchUsdToCny(warnings);

            // 2. Process each platform sequentially with streaming JSON parser to keep memory low
            Map<String, BigDecimal[]> buffMap = fetchBuffPrices(exactNames, graffitiPrefixes, warnings);
            Map<String, BigDecimal> youpinMap = fetchYoupinPrices(exactNames, graffitiPrefixes, warnings);
            Map<String, BigDecimal> steamMap = fetchSteamPrices(exactNames, graffitiPrefixes, warnings);

            // 3. Apply updates without overwriting existing values with null
            LocalDateTime now = LocalDateTime.now();
            int buffHits = 0;
            int youpinHits = 0;
            int steamHits = 0;
            int updatedCount = 0;
            List<CsItem> toSave = new ArrayList<>();

            for (CsItem item : items) {
                if (!StringUtils.hasText(item.getMarketHashName())) {
                    continue;
                }
                String key = item.getMarketHashName().toLowerCase();
                boolean changed = false;

                BigDecimal[] buffPair = findPrice(buffMap, key, graffitiPrefixes);
                if (Objects.nonNull(buffPair)) {
                    BigDecimal askUsd = buffPair[0];
                    BigDecimal bidUsd = buffPair[1];
                    if (Objects.nonNull(askUsd)) {
                        item.setBuffAskPrice(toCny(askUsd, usdToCny));
                        changed = true;
                    }
                    if (Objects.nonNull(bidUsd)) {
                        item.setBuffBidPrice(toCny(bidUsd, usdToCny));
                        changed = true;
                    }
                    if (Objects.nonNull(askUsd) || Objects.nonNull(bidUsd)) {
                        buffHits++;
                    }
                }

                BigDecimal youpinUsd = findPrice(youpinMap, key, graffitiPrefixes);
                if (Objects.nonNull(youpinUsd)) {
                    item.setYoupinPrice(toCny(youpinUsd, usdToCny));
                    youpinHits++;
                    changed = true;
                }

                BigDecimal steamUsd = findPrice(steamMap, key, graffitiPrefixes);
                if (Objects.nonNull(steamUsd)) {
                    item.setSteamPrice(toCny(steamUsd, usdToCny));
                    steamHits++;
                    changed = true;
                }

                if (changed) {
                    item.setPriceSyncedAt(now);
                    toSave.add(item);
                    updatedCount++;
                }
            }

            if (!toSave.isEmpty()) {
                csItemRepository.saveAll(toSave);
            }

            long durationMs = System.currentTimeMillis() - start;
            log.info("[[CsItemPriceSyncService.syncPrices]] done total:{}, updated:{}, buff:{}, youpin:{}, steam:{}, rate:{}, ms:{}, warnings:{}",
                    items.size(), updatedCount, buffHits, youpinHits, steamHits, usdToCny, durationMs, warnings);

            return CsPriceSyncResultOut.builder()
                    .runningSkipped(Boolean.FALSE)
                    .totalItems(items.size())
                    .updatedItems(updatedCount)
                    .buffHitCount(buffHits)
                    .youpinHitCount(youpinHits)
                    .steamHitCount(steamHits)
                    .usdToCny(usdToCny)
                    .syncedAt(now)
                    .durationMs(durationMs)
                    .warnings(warnings)
                    .build();
        } finally {
            running.set(false);
        }
    }

    private BigDecimal fetchUsdToCny(List<String> warnings) {
        HttpURLConnection conn = null;
        try {
            conn = openConnection(URL_RATES);
            try (InputStream is = unwrapStream(conn)) {
                JsonNode root = objectMapper.readTree(is);
                JsonNode cnyNode = root.has("CNY") ? root.get("CNY") : root.path("rates").path("CNY");
                if (Objects.nonNull(cnyNode) && cnyNode.isNumber()) {
                    BigDecimal rate = cnyNode.decimalValue();
                    if (rate.compareTo(new BigDecimal("5")) > 0 && rate.compareTo(new BigDecimal("10")) < 0) {
                        return rate;
                    }
                }
            }
        } catch (Exception e) {
            log.warn("[[CsItemPriceSyncService.fetchUsdToCny]] failed", e);
            warnings.add("exchange_rates fetch failed: " + e.getMessage());
        } finally {
            if (Objects.nonNull(conn)) {
                conn.disconnect();
            }
        }
        return DEFAULT_USD_TO_CNY;
    }

    private Map<String, BigDecimal[]> fetchBuffPrices(Set<String> exactNames, Set<String> graffitiPrefixes, List<String> warnings) {
        Map<String, BigDecimal[]> result = new HashMap<>();
        HttpURLConnection conn = null;
        try {
            conn = openConnection(URL_BUFF);
            try (InputStream is = unwrapStream(conn); JsonParser parser = jsonFactory.createParser(is)) {
                if (parser.nextToken() != JsonToken.START_OBJECT) {
                    return result;
                }
                while (parser.nextToken() != JsonToken.END_OBJECT) {
                    String key = parser.getCurrentName();
                    parser.nextToken();
                    String matched = matchTargetKey(key, exactNames, graffitiPrefixes);
                    if (Objects.isNull(matched)) {
                        parser.skipChildren();
                        continue;
                    }
                    JsonNode node = objectMapper.readTree(parser);
                    BigDecimal ask = readPositiveDecimal(node.path("starting_at").path("price"));
                    BigDecimal bid = readPositiveDecimal(node.path("highest_order").path("price"));
                    if (Objects.nonNull(ask) || Objects.nonNull(bid)) {
                        result.putIfAbsent(matched, new BigDecimal[]{ask, bid});
                    }
                }
            }
        } catch (Exception e) {
            log.warn("[[CsItemPriceSyncService.fetchBuffPrices]] failed", e);
            warnings.add("buff163 fetch failed: " + e.getMessage());
        } finally {
            if (Objects.nonNull(conn)) {
                conn.disconnect();
            }
        }
        return result;
    }

    private Map<String, BigDecimal> fetchYoupinPrices(Set<String> exactNames, Set<String> graffitiPrefixes, List<String> warnings) {
        Map<String, BigDecimal> result = new HashMap<>();
        HttpURLConnection conn = null;
        try {
            conn = openConnection(URL_YOUPIN);
            try (InputStream is = unwrapStream(conn); JsonParser parser = jsonFactory.createParser(is)) {
                if (parser.nextToken() != JsonToken.START_OBJECT) {
                    return result;
                }
                while (parser.nextToken() != JsonToken.END_OBJECT) {
                    String key = parser.getCurrentName();
                    parser.nextToken();
                    String matched = matchTargetKey(key, exactNames, graffitiPrefixes);
                    if (Objects.isNull(matched)) {
                        parser.skipChildren();
                        continue;
                    }
                    JsonNode node = objectMapper.readTree(parser);
                    BigDecimal price = readPositiveDecimal(node);
                    if (Objects.isNull(price) && node.isObject()) {
                        price = readPositiveDecimal(node.path("price"));
                    }
                    if (Objects.nonNull(price)) {
                        result.putIfAbsent(matched, price);
                    }
                }
            }
        } catch (Exception e) {
            log.warn("[[CsItemPriceSyncService.fetchYoupinPrices]] failed", e);
            warnings.add("youpin fetch failed: " + e.getMessage());
        } finally {
            if (Objects.nonNull(conn)) {
                conn.disconnect();
            }
        }
        return result;
    }

    private Map<String, BigDecimal> fetchSteamPrices(Set<String> exactNames, Set<String> graffitiPrefixes, List<String> warnings) {
        Map<String, BigDecimal> result = new HashMap<>();
        HttpURLConnection conn = null;
        try {
            conn = openConnection(URL_STEAM);
            try (InputStream is = unwrapStream(conn); JsonParser parser = jsonFactory.createParser(is)) {
                if (parser.nextToken() != JsonToken.START_OBJECT) {
                    return result;
                }
                while (parser.nextToken() != JsonToken.END_OBJECT) {
                    String key = parser.getCurrentName();
                    parser.nextToken();
                    String matched = matchTargetKey(key, exactNames, graffitiPrefixes);
                    if (Objects.isNull(matched)) {
                        parser.skipChildren();
                        continue;
                    }
                    JsonNode node = objectMapper.readTree(parser);
                    BigDecimal price = firstPositive(
                            readPositiveDecimal(node.path("last_24h")),
                            readPositiveDecimal(node.path("last_7d")),
                            readPositiveDecimal(node.path("last_30d")),
                            readPositiveDecimal(node.path("last_90d")),
                            readPositiveDecimal(node.path("last_ever"))
                    );
                    if (Objects.nonNull(price)) {
                        result.putIfAbsent(matched, price);
                    }
                }
            }
        } catch (Exception e) {
            log.warn("[[CsItemPriceSyncService.fetchSteamPrices]] failed", e);
            warnings.add("steam fetch failed: " + e.getMessage());
        } finally {
            if (Objects.nonNull(conn)) {
                conn.disconnect();
            }
        }
        return result;
    }

    private String matchTargetKey(String rawKey, Set<String> exactNames, Set<String> graffitiPrefixes) {
        if (!StringUtils.hasText(rawKey)) {
            return null;
        }
        String lower = rawKey.toLowerCase();
        if (exactNames.contains(lower)) {
            return lower;
        }
        for (String prefix : graffitiPrefixes) {
            if (lower.startsWith(prefix)) {
                return prefix.substring(0, prefix.length() - 2);
            }
        }
        return null;
    }

    private <T> T findPrice(Map<String, T> map, String lowerKey, Set<String> graffitiPrefixes) {
        T exact = map.get(lowerKey);
        if (Objects.nonNull(exact)) {
            return exact;
        }
        if (graffitiPrefixes.contains(lowerKey + " (")) {
            return map.get(lowerKey);
        }
        return null;
    }

    private BigDecimal readPositiveDecimal(JsonNode node) {
        if (Objects.isNull(node) || node.isNull() || node.isMissingNode()) {
            return null;
        }
        BigDecimal val = null;
        if (node.isNumber()) {
            val = node.decimalValue();
        } else if (node.isTextual()) {
            try {
                val = new BigDecimal(node.asText());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return Objects.nonNull(val) && val.compareTo(BigDecimal.ZERO) > 0 ? val : null;
    }

    private BigDecimal firstPositive(BigDecimal... values) {
        for (BigDecimal v : values) {
            if (Objects.nonNull(v) && v.compareTo(BigDecimal.ZERO) > 0) {
                return v;
            }
        }
        return null;
    }

    private BigDecimal toCny(BigDecimal usd, BigDecimal rate) {
        return usd.multiply(rate).setScale(2, RoundingMode.HALF_UP);
    }

    private HttpURLConnection openConnection(String urlStr) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
        conn.setReadTimeout(READ_TIMEOUT_MS);
        conn.setInstanceFollowRedirects(true);
        conn.setRequestProperty("User-Agent", "leo-cs-price-sync/1.0");
        conn.setRequestProperty("Accept", "application/json");
        conn.setRequestProperty("Accept-Encoding", "gzip");
        int code = conn.getResponseCode();
        if (code != HttpURLConnection.HTTP_OK) {
            conn.disconnect();
            throw new IOException("HTTP " + code + " for " + urlStr);
        }
        return conn;
    }

    private InputStream unwrapStream(HttpURLConnection conn) throws IOException {
        BufferedInputStream bis = new BufferedInputStream(conn.getInputStream());
        bis.mark(2);
        int b1 = bis.read();
        int b2 = bis.read();
        bis.reset();
        String encoding = conn.getContentEncoding();
        if ((Objects.nonNull(encoding) && encoding.toLowerCase().contains("gzip")) || (b1 == 0x1f && b2 == 0x8b)) {
            return new GZIPInputStream(bis);
        }
        return bis;
    }
}
