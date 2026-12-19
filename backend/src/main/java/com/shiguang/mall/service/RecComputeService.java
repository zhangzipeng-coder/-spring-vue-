package com.shiguang.mall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.shiguang.mall.common.DateUtils;
import com.shiguang.mall.common.JsonUtils;
import com.shiguang.mall.entity.Entities;
import com.shiguang.mall.mapper.RecItemSimilarityMapper;
import com.shiguang.mall.mapper.RecItemStatMapper;
import com.shiguang.mall.mapper.RecUserProfileMapper;
import com.shiguang.mall.recommend.FeatureEngine;
import com.shiguang.mall.recommend.RecModels.*;
import com.shiguang.mall.recommend.RecSignals;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class RecComputeService {
    private static final Logger log = LoggerFactory.getLogger(RecComputeService.class);
    private static final Object PROFILE_LOCK = new Object();

    private final RecDataService recData;
    private final RecConfigService configService;
    private final RecItemSimilarityMapper similarityMapper;
    private final RecItemStatMapper statMapper;
    private final RecUserProfileMapper profileMapper;
    private final TransactionTemplate tx;
    private final EvalService evalService;

    public RecComputeService(RecDataService recData, RecConfigService configService, RecItemSimilarityMapper similarityMapper,
                             RecItemStatMapper statMapper, RecUserProfileMapper profileMapper, TransactionTemplate tx,
                             EvalService evalService) {
        this.recData = recData;
        this.configService = configService;
        this.similarityMapper = similarityMapper;
        this.statMapper = statMapper;
        this.profileMapper = profileMapper;
        this.tx = tx;
        this.evalService = evalService;
    }

    public Map<String, Object> computeStat() {
        long start = System.currentTimeMillis();
        RecConfigPayload config = configService.getActive().payload();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime from = now.minusDays(7);
        List<Entities.UserBehavior> rows = recData.loadAllBehaviors(RecSignals.POSITIVE, from, now.plusSeconds(1));
        List<RecSignals.EffectiveEvent> events = RecSignals.effectiveEvents(rows, from, now, config.behaviorWeights(), 7.0);
        Map<Long, double[]> agg = new HashMap<>();
        for (RecSignals.EffectiveEvent e : events) {
            double[] a = agg.computeIfAbsent(e.productId(), k -> new double[5]);
            a[0] += e.weight();
            switch (e.type()) {
                case "VIEW" -> a[1] += 1;
                case "FAVORITE" -> a[2] += 1;
                case "CART" -> a[3] += 1;
                case "PURCHASE" -> a[4] += 1;
                default -> {}
            }
        }
        List<Entities.RecItemStat> stats = new ArrayList<>();
        for (Map.Entry<Long, double[]> e : agg.entrySet()) {
            double[] a = e.getValue();
            Entities.RecItemStat st = new Entities.RecItemStat();
            st.setProductId(e.getKey());
            st.setView7d((int) a[1]);
            st.setFavorite7d((int) a[2]);
            st.setCart7d((int) a[3]);
            st.setPurchase7d((int) a[4]);
            st.setHotScore(BigDecimal.valueOf(Math.log(1 + a[0]) * 10.0).setScale(4, RoundingMode.HALF_UP));
            st.setUpdatedAt(now);
            stats.add(st);
        }
        tx.executeWithoutResult(status -> {
            statMapper.delete(null);
            for (Entities.RecItemStat st : stats) statMapper.insert(st);
        });
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("products", stats.size());
        result.put("events", events.size());
        result.put("elapsedMs", System.currentTimeMillis() - start);
        return result;
    }

    public Map<String, Object> computeSimilarity() {
        long start = System.currentTimeMillis();
        RecConfigPayload config = configService.getActive().payload();
        Params params = config.params();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime from = now.minusDays(90);
        List<ProductFeature> sellable = recData.loadSellableFeatures();
        Set<Long> candidateIds = new HashSet<>();
        for (ProductFeature p : sellable) candidateIds.add(p.id());
        List<Entities.UserBehavior> rows = recData.loadAllBehaviors(RecSignals.POSITIVE, from, now.plusSeconds(1));
        List<RecSignals.EffectiveEvent> events = RecSignals.effectiveEvents(rows, from, now, config.behaviorWeights(), params.halfLifeDays());
        Map<Long, Map<Long, Double>> cf = FeatureEngine.buildItemCf(RecSignals.toUserItemWeights(events), candidateIds, params.similarity());
        Map<Long, Map<Long, Double>> content = FeatureEngine.buildContentNeighbors(sellable, params.similarity());
        double iw = params.similarity().itemcfWeight();
        double cw = params.similarity().contentWeight();
        List<Entities.RecItemSimilarity> resultRows = new ArrayList<>();
        for (ProductFeature p : sellable) {
            long itemId = p.id();
            Map<Long, Double> cfN = cf.getOrDefault(itemId, Map.of());
            Map<Long, Double> ctN = content.getOrDefault(itemId, Map.of());
            Set<Long> union = new LinkedHashSet<>();
            union.addAll(cfN.keySet());
            union.addAll(ctN.keySet());
            List<Entities.RecItemSimilarity> temp = new ArrayList<>();
            for (Long neighbor : union) {
                if (neighbor == itemId) continue;
                double cfv = cfN.getOrDefault(neighbor, 0.0);
                double ctv = ctN.getOrDefault(neighbor, 0.0);
                double fin = iw * cfv + cw * ctv;
                if (fin <= 0) continue;
                Entities.RecItemSimilarity r = new Entities.RecItemSimilarity();
                r.setItemId(itemId);
                r.setSimilarItemId(neighbor);
                r.setItemcfScore(BigDecimal.valueOf(cfv).setScale(6, RoundingMode.HALF_UP));
                r.setContentScore(BigDecimal.valueOf(ctv).setScale(6, RoundingMode.HALF_UP));
                r.setFinalScore(BigDecimal.valueOf(fin).setScale(6, RoundingMode.HALF_UP));
                r.setComputedAt(now);
                temp.add(r);
            }
            temp.sort((a, b) -> {
                int c = b.getFinalScore().compareTo(a.getFinalScore());
                return c != 0 ? c : Long.compare(a.getSimilarItemId(), b.getSimilarItemId());
            });
            int limit = Math.min(100, temp.size());
            for (int i = 0; i < limit; i++) {
                temp.get(i).setRankNo(i + 1);
                resultRows.add(temp.get(i));
            }
        }
        tx.executeWithoutResult(status -> {
            similarityMapper.delete(null);
            for (Entities.RecItemSimilarity r : resultRows) similarityMapper.insert(r);
        });
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("items", sellable.size());
        result.put("rows", resultRows.size());
        result.put("elapsedMs", System.currentTimeMillis() - start);
        return result;
    }

    private Entities.RecUserProfile toProfileEntity(long userId, RecSignals.ProfileResult pr, LocalDateTime now) {
        Entities.RecUserProfile row = new Entities.RecUserProfile();
        row.setUserId(userId);
        Map<String, Double> cats = new LinkedHashMap<>();
        pr.categoryWeights().forEach((k, v) -> cats.put(String.valueOf(k), v));
        row.setCategoryWeights(JsonUtils.toJson(cats));
        row.setTagWeights(JsonUtils.toJson(pr.tagWeights()));
        if (pr.priceLow() != null && pr.priceHigh() != null) {
            Map<String, Object> band = new LinkedHashMap<>();
            band.put("low", pr.priceLow());
            band.put("high", pr.priceHigh());
            row.setPriceBand(JsonUtils.toJson(band));
        } else {
            row.setPriceBand(null);
        }
        row.setViewCount(pr.viewCount());
        row.setFavoriteCount(pr.favoriteCount());
        row.setCartCount(pr.cartCount());
        row.setPurchaseCount(pr.purchaseCount());
        row.setEffectiveBehaviorCount(pr.effectiveCount());
        row.setProfileStage(pr.stage());
        row.setLastActiveAt(pr.lastActiveAt());
        row.setRebuiltAt(now);
        return row;
    }

    public Map<String, Object> computeProfileFull() {
        synchronized (PROFILE_LOCK) {
            long start = System.currentTimeMillis();
            RecConfigPayload config = configService.getActive().payload();
            Params params = config.params();
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime from = now.minusDays(90);
            List<Entities.UserBehavior> rows = recData.loadAllBehaviors(RecSignals.POSITIVE, from, now.plusSeconds(1));
            List<RecSignals.EffectiveEvent> events = RecSignals.effectiveEvents(rows, from, now, config.behaviorWeights(), params.halfLifeDays());
            Map<Long, List<RecSignals.EffectiveEvent>> byUser = RecSignals.groupByUser(events);
            Map<Long, ProductFeature> features = recData.allProductFeatures();
            List<Entities.RecUserProfile> profiles = new ArrayList<>();
            for (Map.Entry<Long, List<RecSignals.EffectiveEvent>> e : byUser.entrySet()) {
                RecSignals.ProfileResult pr = RecSignals.buildProfile(e.getValue(), features, params.sparseMax(), params.matureMin());
                profiles.add(toProfileEntity(e.getKey(), pr, now));
            }
            tx.executeWithoutResult(status -> {
                profileMapper.delete(null);
                for (Entities.RecUserProfile p : profiles) profileMapper.insert(p);
            });
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("users", profiles.size());
            result.put("events", events.size());
            result.put("elapsedMs", System.currentTimeMillis() - start);
            return result;
        }
    }

    /** 内置增量画像（不写 job_execution，不可手动触发）。 */
    public int computeProfileIncremental() {
        synchronized (PROFILE_LOCK) {
            RecConfigPayload config = configService.getActive().payload();
            Params params = config.params();
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime from = now.minusDays(90);
            List<Entities.UserBehavior> rows = recData.loadAllBehaviors(RecSignals.POSITIVE, from, now.plusSeconds(1));
            if (rows.isEmpty()) return 0;
            Map<Long, LocalDateTime> latestRaw = new HashMap<>();
            for (Entities.UserBehavior b : rows) {
                LocalDateTime t = b.getOccurredAt();
                latestRaw.merge(b.getUserId(), t, (a, c) -> a.isAfter(c) ? a : c);
            }
            Map<Long, Entities.RecUserProfile> existing = new HashMap<>();
            for (Entities.RecUserProfile p : profileMapper.selectList(null)) existing.put(p.getUserId(), p);
            Set<Long> dirty = new HashSet<>();
            for (Map.Entry<Long, LocalDateTime> e : latestRaw.entrySet()) {
                Entities.RecUserProfile p = existing.get(e.getKey());
                if (p == null || p.getRebuiltAt() == null || e.getValue().isAfter(p.getRebuiltAt())) dirty.add(e.getKey());
            }
            if (dirty.isEmpty()) return 0;
            List<RecSignals.EffectiveEvent> events = RecSignals.effectiveEvents(rows, from, now, config.behaviorWeights(), params.halfLifeDays());
            Map<Long, List<RecSignals.EffectiveEvent>> byUser = RecSignals.groupByUser(events);
            Map<Long, ProductFeature> features = recData.allProductFeatures();
            tx.executeWithoutResult(status -> {
                for (Long uid : dirty) {
                    List<RecSignals.EffectiveEvent> ue = byUser.getOrDefault(uid, List.of());
                    if (ue.isEmpty()) continue;
                    RecSignals.ProfileResult pr = RecSignals.buildProfile(ue, features, params.sparseMax(), params.matureMin());
                    Entities.RecUserProfile entity = toProfileEntity(uid, pr, now);
                    if (existing.containsKey(uid)) profileMapper.updateById(entity); else profileMapper.insert(entity);
                }
            });
            return dirty.size();
        }
    }

    public Map<String, Object> computeEval(Long adminId) {
        return evalService.run(adminId);
    }
}
