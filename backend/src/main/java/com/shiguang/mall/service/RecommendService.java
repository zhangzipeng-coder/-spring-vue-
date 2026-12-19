package com.shiguang.mall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.shiguang.mall.common.*;
import com.shiguang.mall.entity.Entities;
import com.shiguang.mall.mapper.ProductMapper;
import com.shiguang.mall.mapper.RecExposureMapper;
import com.shiguang.mall.recommend.RecEngine;
import com.shiguang.mall.recommend.RecModels.*;
import com.shiguang.mall.recommend.RecSignals;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class RecommendService {
    private static final Logger log = LoggerFactory.getLogger(RecommendService.class);
    private static final Set<String> USER_SCENES = Set.of("HOME_FEED", "PRODUCT_SIMILAR", "CART_RELATED");

    private final RecConfigService configService;
    private final RecDataService recData;
    private final RecExposureMapper exposureMapper;
    private final ProductMapper productMapper;
    private final BehaviorService behaviorService;

    public RecommendService(RecConfigService configService, RecDataService recData, RecExposureMapper exposureMapper,
                            ProductMapper productMapper, BehaviorService behaviorService) {
        this.configService = configService;
        this.recData = recData;
        this.exposureMapper = exposureMapper;
        this.productMapper = productMapper;
        this.behaviorService = behaviorService;
    }

    public record RecItemView(ProductFeature product, String reasonCode, String reasonText, double score,
                              List<String> recallSources, int rankNo) {}

    public record RecOutcome(String requestId, String scene, int configVersion, List<RecItemView> items) {}

    public Map<String, Object> recommendForUser(Long userId, String scene, Integer size, Long contextProductId) {
        if (scene == null || !USER_SCENES.contains(scene)) {
            throw new BizException(org.springframework.http.HttpStatus.BAD_REQUEST, "REC_SCENE_NOT_ALLOWED", "当前场景不允许由用户端直接请求");
        }
        int defaultSize = "HOME_FEED".equals(scene) ? 12 : 8;
        int sz = size == null ? defaultSize : size;
        if (sz < 1 || sz > 20) throw BizException.validation("size 需为 1-20");
        if ("PRODUCT_SIMILAR".equals(scene)) {
            if (contextProductId == null) throw new BizException(org.springframework.http.HttpStatus.BAD_REQUEST, "REC_CONTEXT_REQUIRED", "相似推荐必须提供有效的 contextProductId");
            Entities.Product ctxProduct = productMapper.selectById(contextProductId);
            if (ctxProduct == null || ctxProduct.getDeletedAt() != null) {
                throw new BizException(org.springframework.http.HttpStatus.BAD_REQUEST, "REC_CONTEXT_REQUIRED", "contextProductId 对应商品不存在");
            }
        }
        RecOutcome outcome = execute(userId, scene, sz, contextProductId, HardFilter.none(), true, true, true);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("requestId", outcome.requestId());
        data.put("scene", outcome.scene());
        data.put("configVersion", outcome.configVersion());
        List<Map<String, Object>> items = new ArrayList<>();
        for (RecItemView v : outcome.items()) {
            ProductFeature p = v.product();
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("productId", p.id());
            item.put("name", p.name());
            item.put("subtitle", p.subtitle());
            item.put("mainImage", p.mainImage());
            item.put("price", BigDecimal.valueOf(p.price()).setScale(2, RoundingMode.HALF_UP));
            item.put("originalPrice", p.originalPrice());
            item.put("stock", p.stock());
            item.put("categoryId", p.categoryId());
            item.put("categoryName", p.categoryName());
            item.put("salesCount", p.salesCount());
            item.put("ratingAvg", p.ratingAvg());
            item.put("reviewCount", p.reviewCount());
            item.put("reasonCode", v.reasonCode());
            item.put("reasonText", v.reasonText());
            items.add(item);
        }
        data.put("items", items);
        return data;
    }

    public Map<String, Object> recommendForAi(Long userId, HardFilter hardFilter, int size, boolean excludePurchased) {
        if (size < 1 || size > 5) throw BizException.validation("AI 推荐数量需为 1-5");
        RecOutcome outcome = execute(userId, "AI_CHAT", size, null, hardFilter == null ? HardFilter.none() : hardFilter,
                excludePurchased, true, true);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("requestId", outcome.requestId());
        data.put("scene", outcome.scene());
        data.put("configVersion", outcome.configVersion());
        List<Map<String, Object>> items = new ArrayList<>();
        for (RecItemView v : outcome.items()) {
            ProductFeature p = v.product();
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("productId", p.id());
            item.put("name", p.name());
            item.put("subtitle", p.subtitle());
            item.put("image", p.mainImage());
            item.put("mainImage", p.mainImage());
            item.put("price", BigDecimal.valueOf(p.price()).setScale(2, RoundingMode.HALF_UP));
            item.put("stock", p.stock());
            item.put("categoryId", p.categoryId());
            item.put("categoryName", p.categoryName());
            item.put("tags", p.tags());
            item.put("reasonCode", v.reasonCode());
            item.put("reasonText", v.reasonText());
            item.put("requestId", outcome.requestId());
            items.add(item);
        }
        data.put("items", items);
        return data;
    }

    private RecOutcome execute(Long userId, String scene, int size, Long contextProductId, HardFilter hardFilter,
                               boolean excludePurchased, boolean diversify, boolean explore) {
        RecConfigService.ActiveConfig active = configService.getActive();
        RecConfigPayload config = active.payload();
        int configVersion = active.entity() == null ? 1 : active.entity().getVersionNo();
        LocalDateTime now = LocalDateTime.now();

        List<ProductFeature> sellable = recData.loadSellableFeatures();
        Map<Long, ProductFeature> sellableMap = new HashMap<>();
        for (ProductFeature p : sellable) sellableMap.put(p.id(), p);

        List<RecSignals.EffectiveEvent> events = recData.onlineHistoryEvents(userId, config, now);
        Map<Long, Double> historyWeights = RecSignals.productWeights(events);
        UserProfileData profile = recData.loadProfile(userId);
        ExplicitPref explicit = recData.loadExplicitPref(userId);
        Set<Long> purchased = recData.loadBehaviorProductSet(userId, "PURCHASE", now.minusDays(config.params().suppress().purchasedDays()));
        Set<Long> disliked = recData.loadBehaviorProductSet(userId, "DISLIKE", now.minusDays(config.params().suppress().dislikedDays()));
        Map<Long, Integer> cartAll = recData.loadCartQuantities(userId);
        Map<Long, Integer> cartSeed = new LinkedHashMap<>();
        for (Map.Entry<Long, Integer> e : cartAll.entrySet()) {
            if (sellableMap.containsKey(e.getKey())) cartSeed.put(e.getKey(), e.getValue());
        }
        Map<Long, Map<Long, SimScores>> similarities = recData.loadSimilarities();
        Map<Long, Double> hotScores = recData.loadHotScores();

        boolean isAi = "AI_CHAT".equals(scene);
        RecContext ctx = new RecContext(scene, size, config, sellable, similarities, hotScores, historyWeights,
                "PRODUCT_SIMILAR".equals(scene) ? contextProductId : null, cartAll, cartSeed, purchased, disliked,
                isAi ? excludePurchased : true, hardFilter, diversify, explore && !isAi && !"PRODUCT_SIMILAR".equals(scene),
                now, profile, explicit, events.size());

        List<RecCandidate> candidates = RecEngine.recommend(ctx);
        String requestId = Ids.uuid32();
        List<RecItemView> views = new ArrayList<>();
        List<Entities.RecExposure> exposures = new ArrayList<>();
        int rank = 1;
        for (RecCandidate c : candidates) {
            views.add(new RecItemView(c.product(), c.reasonCode(), c.reasonText(), c.finalScore(), c.recallSources(), rank));
            Entities.RecExposure ex = new Entities.RecExposure();
            ex.setRequestId(requestId);
            ex.setUserId(userId);
            ex.setScene(scene);
            ex.setProductId(c.product().id());
            ex.setCategoryId(c.product().categoryId());
            ex.setConfigVersion(configVersion);
            ex.setRecallSources(JsonUtils.toJson(c.recallSources()));
            ex.setScore(BigDecimal.valueOf(DateUtils.round6(c.finalScore())).setScale(6, RoundingMode.HALF_UP));
            ex.setRankNo(rank);
            ex.setReasonCode(c.reasonCode());
            ex.setCreatedAt(now);
            exposures.add(ex);
            rank++;
        }
        if (!exposures.isEmpty()) {
            try {
                for (Entities.RecExposure ex : exposures) exposureMapper.insert(ex);
            } catch (Exception e) {
                log.error("写入推荐曝光失败 requestId={} scene={}，推荐结果仍正常返回", requestId, scene, e);
            }
        }
        return new RecOutcome(requestId, scene, configVersion, views);
    }

    public Map<String, Object> reportExposures(Long userId, String requestId, List<Long> productIds) {
        if (productIds == null || productIds.isEmpty() || productIds.size() > 50) throw BizException.validation("productIds 需为 1-50 个");
        int updated = 0;
        LocalDateTime now = LocalDateTime.now();
        for (Long pid : new LinkedHashSet<>(productIds)) {
            if (pid == null) continue;
            updated += exposureMapper.update(null, Wrappers.<Entities.RecExposure>lambdaUpdate()
                    .eq(Entities.RecExposure::getRequestId, requestId)
                    .eq(Entities.RecExposure::getUserId, userId)
                    .eq(Entities.RecExposure::getProductId, pid)
                    .isNull(Entities.RecExposure::getViewedAt)
                    .set(Entities.RecExposure::getViewedAt, now));
        }
        return Map.of("updated", updated);
    }

    public void dislike(Long userId, Long productId, String scene, String requestId) {
        Entities.Product p = productMapper.selectById(productId);
        if (p == null || p.getDeletedAt() != null) throw BizException.notFound("商品不存在");
        RecConfigPayload config = configService.getActive().payload();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime since = now.minusDays(config.params().suppress().dislikedDays());
        Long existing = recData.loadUserBehaviors(userId, List.of("DISLIKE"), since, null).stream()
                .filter(b -> productId.equals(b.getProductId())).count();
        if (existing > 0) return;
        String sc = scene == null || scene.isBlank() ? "HOME_FEED" : scene.trim();
        if (sc.length() > 30) throw BizException.validation("scene 过长");
        behaviorService.recordServer(userId, "DISLIKE", productId, sc, requestId, null, null, now);
    }

    public Map<String, Object> dashboard(String from, String to) {
        DateUtils.DateRange range = DateUtils.range(from, to);
        Map<String, Object> totals = exposureMapper.cohortTotals(range.start(), range.endExclusive());
        long exposureCount = lv(totals == null ? null : totals.get("exposureCount"));
        long clickedCount = lv(totals == null ? null : totals.get("clickedCount"));
        long orderedCohort = lv(totals == null ? null : totals.get("orderedCount"));
        long attributedOrders = exposureMapper.countAttributedOrders(range.start(), range.endExclusive());
        long sellableProductCount = recData.loadSellableFeatures().size();
        long distinctReturned = exposureMapper.countReturnedDistinctProducts(range.start(), range.endExclusive());
        Double coverage = sellableProductCount > 0 ? DateUtils.round4((double) distinctReturned / sellableProductCount) : null;
        long returnedExposures = exposureMapper.selectCount(Wrappers.<Entities.RecExposure>lambdaQuery()
                .ge(Entities.RecExposure::getCreatedAt, range.start()).lt(Entities.RecExposure::getCreatedAt, range.endExclusive()));
        Double divRaw = exposureMapper.diversity(range.start(), range.endExclusive());
        Double diversity = returnedExposures > 0 && divRaw != null ? DateUtils.round4(divRaw) : null;
        RecConfigService.ActiveConfig active = configService.getActive();

        Map<String, Object> overview = new LinkedHashMap<>();
        overview.put("exposureCount", exposureCount);
        overview.put("clickCount", clickedCount);
        overview.put("ctr", DateUtils.ratio(clickedCount, exposureCount));
        overview.put("orderedCount", orderedCohort);
        overview.put("exposureOrderCvr", DateUtils.ratio(orderedCohort, exposureCount));
        overview.put("clickOrderCvr", DateUtils.ratio(orderedCohort, clickedCount));
        overview.put("attributedOrders", attributedOrders);
        overview.put("coverage", coverage);
        overview.put("diversity", diversity);
        overview.put("sellableProductCount", sellableProductCount);
        overview.put("activeConfigVersion", active.entity() == null ? 1 : active.entity().getVersionNo());

        List<Map<String, Object>> byScene = new ArrayList<>();
        for (Map<String, Object> row : exposureMapper.cohortByScene(range.start(), range.endExclusive())) {
            long e = lv(row.get("exposureCount"));
            long c = lv(row.get("clickedCount"));
            long o = lv(row.get("orderedCount"));
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("scene", row.get("scene"));
            m.put("exposureCount", e);
            m.put("ctr", DateUtils.ratio(c, e));
            m.put("exposureOrderCvr", DateUtils.ratio(o, e));
            m.put("clickOrderCvr", DateUtils.ratio(o, c));
            byScene.add(m);
        }

        Map<String, long[]> cohortByDay = new HashMap<>();
        for (Map<String, Object> row : exposureMapper.cohortTrend(range.start(), range.endExclusive())) {
            String d = String.valueOf(row.get("d"));
            cohortByDay.put(d, new long[]{lv(row.get("exposureCount")), lv(row.get("clickedCount"))});
        }
        Map<String, Long> attrByDay = new HashMap<>();
        for (Map<String, Object> row : exposureMapper.attributedTrend(range.start(), range.endExclusive())) {
            attrByDay.put(String.valueOf(row.get("d")), lv(row.get("cnt")));
        }
        List<Map<String, Object>> trend = new ArrayList<>();
        for (LocalDate d = range.from(); !d.isAfter(range.to()); d = d.plusDays(1)) {
            String key = d.toString();
            long[] c = cohortByDay.getOrDefault(key, new long[]{0, 0});
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("date", key);
            m.put("exposureCount", c[0]);
            m.put("ctr", DateUtils.ratio(c[1], c[0]));
            m.put("attributedOrders", attrByDay.getOrDefault(key, 0L));
            trend.add(m);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        Map<String, Object> rangeMap = new LinkedHashMap<>();
        rangeMap.put("from", range.from().toString());
        rangeMap.put("to", range.to().toString());
        result.put("range", rangeMap);
        result.put("overview", overview);
        result.put("byScene", byScene);
        result.put("trend", trend);
        return result;
    }

    private long lv(Object o) {
        if (o == null) return 0;
        if (o instanceof Number n) return n.longValue();
        try { return Long.parseLong(o.toString()); } catch (Exception e) { return 0; }
    }
}
