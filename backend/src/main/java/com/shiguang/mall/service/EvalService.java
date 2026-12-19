package com.shiguang.mall.service;

import com.shiguang.mall.common.BizException;
import com.shiguang.mall.common.Ids;
import com.shiguang.mall.common.JsonUtils;
import com.shiguang.mall.entity.Entities;
import com.shiguang.mall.mapper.RecEvalReportMapper;
import com.shiguang.mall.recommend.EvalMetrics;
import com.shiguang.mall.recommend.FeatureEngine;
import com.shiguang.mall.recommend.RecEngine;
import com.shiguang.mall.recommend.RecModels.*;
import com.shiguang.mall.recommend.RecSignals;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class EvalService {
    private static final int K = 10;
    private static final int SAMPLE_SEED = 20260101;
    private static final List<String> ALGORITHMS = List.of("POPULAR", "ITEMCF", "CONTENT", "HYBRID", "HYBRID_RERANK");

    private final RecDataService recData;
    private final RecConfigService configService;
    private final RecEvalReportMapper reportMapper;
    private final TransactionTemplate tx;

    public EvalService(RecDataService recData, RecConfigService configService, RecEvalReportMapper reportMapper, TransactionTemplate tx) {
        this.recData = recData;
        this.configService = configService;
        this.reportMapper = reportMapper;
        this.tx = tx;
    }

    public Map<String, Object> run(Long adminId) {
        LocalDateTime t1 = LocalDate.now().atStartOfDay();
        LocalDateTime t0 = t1.minusDays(7);
        LocalDateTime trainStart = t0.minusDays(30);
        RecConfigService.ActiveConfig active = configService.getActive();
        RecConfigPayload config = active.payload();
        int configVersion = active.entity() == null ? 1 : active.entity().getVersionNo();
        Params params = config.params();

        List<ProductFeature> candidates = recData.loadOnSaleFeatures();
        if (candidates.size() < 20) {
            throw new BizException(org.springframework.http.HttpStatus.UNPROCESSABLE_ENTITY, "EVAL_INSUFFICIENT_DATA",
                    "EVAL_INSUFFICIENT_DATA: 候选在售商品不足 20 个");
        }
        Map<Long, Long> itemCategories = new HashMap<>();
        for (ProductFeature p : candidates) itemCategories.put(p.id(), p.categoryId());
        Set<Long> candidateIds = itemCategories.keySet();

        List<Entities.UserBehavior> trainRows = recData.loadAllBehaviors(RecSignals.POSITIVE, trainStart, t0);
        List<Entities.UserBehavior> testRows = recData.loadAllBehaviors(RecSignals.POSITIVE, t0, t1);
        List<RecSignals.EffectiveEvent> trainEvents = RecSignals.effectiveEvents(trainRows, trainStart, t1, config.behaviorWeights(), params.halfLifeDays());
        List<RecSignals.EffectiveEvent> testEvents = RecSignals.effectiveEvents(testRows, t0, t1, config.behaviorWeights(), params.halfLifeDays());

        Map<Long, List<RecSignals.EffectiveEvent>> trainByUser = RecSignals.groupByUser(trainEvents);
        Map<Long, List<RecSignals.EffectiveEvent>> testByUser = RecSignals.groupByUser(testEvents);
        Map<Long, Set<Long>> heldOut = new HashMap<>();
        for (Map.Entry<Long, List<RecSignals.EffectiveEvent>> e : testByUser.entrySet()) {
            Set<Long> trainProducts = new HashSet<>();
            for (RecSignals.EffectiveEvent te : trainByUser.getOrDefault(e.getKey(), List.of())) trainProducts.add(te.productId());
            Set<Long> hold = new LinkedHashSet<>();
            for (RecSignals.EffectiveEvent te : e.getValue()) {
                if (!trainProducts.contains(te.productId()) && candidateIds.contains(te.productId())) hold.add(te.productId());
            }
            if (!hold.isEmpty()) heldOut.put(e.getKey(), hold);
        }
        List<Long> eligible = new ArrayList<>();
        for (Map.Entry<Long, List<RecSignals.EffectiveEvent>> e : trainByUser.entrySet()) {
            if (e.getValue().size() >= 3 && heldOut.containsKey(e.getKey())) eligible.add(e.getKey());
        }
        Collections.sort(eligible);
        if (eligible.size() < 10) {
            throw new BizException(org.springframework.http.HttpStatus.UNPROCESSABLE_ENTITY, "EVAL_INSUFFICIENT_DATA",
                    "EVAL_INSUFFICIENT_DATA: 合格用户不足 10 人（当前 " + eligible.size() + " 人）");
        }
        if (eligible.size() > 1000) {
            Collections.shuffle(eligible, new Random(SAMPLE_SEED));
            eligible = new ArrayList<>(eligible.subList(0, 1000));
            Collections.sort(eligible);
        }
        Set<Long> eligibleSet = new HashSet<>(eligible);

        // 仅用训练窗口行为构造评测模型
        List<UserItemWeight> trainUserItems = new ArrayList<>();
        for (Long uid : eligible) {
            for (Map.Entry<Long, Double> w : RecSignals.productWeights(trainByUser.get(uid)).entrySet()) {
                if (candidateIds.contains(w.getKey())) trainUserItems.add(new UserItemWeight(uid, w.getKey(), w.getValue()));
            }
        }
        Map<Long, Map<Long, Double>> cfMap = FeatureEngine.buildItemCf(trainUserItems, candidateIds, params.similarity());
        Map<Long, Map<Long, Double>> contentMap = FeatureEngine.buildContentNeighbors(candidates, params.similarity());
        Map<Long, Map<Long, SimScores>> simMap = new HashMap<>();
        for (Map.Entry<Long, Map<Long, Double>> e : cfMap.entrySet()) {
            for (Map.Entry<Long, Double> n : e.getValue().entrySet()) {
                simMap.computeIfAbsent(e.getKey(), k -> new HashMap<>()).merge(n.getKey(), new SimScores(n.getValue(), 0), (a, b) -> new SimScores(Math.max(a.cf(), b.cf()), a.content()));
            }
        }
        for (Map.Entry<Long, Map<Long, Double>> e : contentMap.entrySet()) {
            for (Map.Entry<Long, Double> n : e.getValue().entrySet()) {
                simMap.computeIfAbsent(e.getKey(), k -> new HashMap<>()).merge(n.getKey(), new SimScores(0, n.getValue()), (a, b) -> new SimScores(a.cf(), Math.max(a.content(), b.content())));
            }
        }
        // 训练窗口热度（半衰期 7 天，参考时刻 T1）
        List<RecSignals.EffectiveEvent> hotEvents = RecSignals.effectiveEvents(trainRows, trainStart, t1, config.behaviorWeights(), 7.0);
        Map<Long, Double> sMap = new HashMap<>();
        for (RecSignals.EffectiveEvent e : hotEvents) sMap.merge(e.productId(), e.weight(), Double::sum);
        Map<Long, Double> trainHot = new HashMap<>();
        for (Map.Entry<Long, Double> e : sMap.entrySet()) trainHot.put(e.getKey(), Math.log(1 + e.getValue()) * 10.0);

        Map<Long, ProductFeature> allFeatures = recData.allProductFeatures();
        Map<Long, ExplicitPref> explicitMap = new HashMap<>();
        for (Long uid : eligible) explicitMap.put(uid, recData.loadExplicitPref(uid));

        Map<String, List<EvalMetrics.UserResult>> resultsByAlgo = new LinkedHashMap<>();
        for (String a : ALGORITHMS) resultsByAlgo.put(a, new ArrayList<>());
        Map<Long, ProductFeature> candidateById = new HashMap<>();
        for (ProductFeature p : candidates) candidateById.put(p.id(), p);

        for (Long uid : eligible) {
            List<RecSignals.EffectiveEvent> userEvents = trainByUser.get(uid);
            Set<Long> interacted = new HashSet<>();
            for (RecSignals.EffectiveEvent e : userEvents) interacted.add(e.productId());
            Map<Long, Double> userWeights = RecSignals.productWeights(userEvents);
            Set<Long> truth = heldOut.get(uid);
            List<ProductFeature> pool = candidates.stream().filter(p -> !interacted.contains(p.id())).toList();

            resultsByAlgo.get("POPULAR").add(new EvalMetrics.UserResult(
                    topByScore(pool, p -> trainHot.getOrDefault(p.id(), 0.0)), truth));

            resultsByAlgo.get("ITEMCF").add(new EvalMetrics.UserResult(
                    topByNeighbor(pool, userWeights, cfMap), truth));
            resultsByAlgo.get("CONTENT").add(new EvalMetrics.UserResult(
                    topByNeighbor(pool, userWeights, contentMap), truth));

            RecSignals.ProfileResult pr = RecSignals.buildProfile(userEvents, allFeatures, params.sparseMax(), params.matureMin());
            UserProfileData profileData = new UserProfileData(pr.categoryWeights(), pr.tagWeights(), pr.priceLow(), pr.priceHigh(), pr.effectiveCount(), pr.stage());
            for (String algo : List.of("HYBRID", "HYBRID_RERANK")) {
                boolean rerank = "HYBRID_RERANK".equals(algo);
                RecContext ctx = new RecContext("HOME_FEED", K, config, candidates, simMap, trainHot, userWeights,
                        null, Map.of(), Map.of(), interacted, Set.of(), true, HardFilter.none(), rerank, rerank,
                        t1, profileData, explicitMap.get(uid), userEvents.size());
                List<RecCandidate> recs = RecEngine.recommend(ctx);
                List<Long> ids = new ArrayList<>();
                for (RecCandidate c : recs) ids.add(c.product().id());
                resultsByAlgo.get(algo).add(new EvalMetrics.UserResult(ids, truth));
            }
        }

        String batchId = Ids.uuid36();
        LocalDateTime now = LocalDateTime.now();
        Map<String, Object> paramsSnapshot = new LinkedHashMap<>();
        paramsSnapshot.put("configVersion", configVersion);
        paramsSnapshot.put("trainStart", trainStart);
        paramsSnapshot.put("trainEnd", t0);
        paramsSnapshot.put("testStart", t0);
        paramsSnapshot.put("testEnd", t1);
        paramsSnapshot.put("k", K);
        paramsSnapshot.put("sampleSeed", SAMPLE_SEED);
        paramsSnapshot.put("candidateCount", candidates.size());
        paramsSnapshot.put("stageWeights", config.stageWeights());
        paramsSnapshot.put("behaviorWeights", config.behaviorWeights());
        paramsSnapshot.put("params", params);
        String paramsJson = JsonUtils.toJson(paramsSnapshot);

        List<Entities.RecEvalReport> reports = new ArrayList<>();
        int n = eligible.size();
        for (String algo : ALGORITHMS) {
            EvalMetrics.Metrics m = EvalMetrics.compute(resultsByAlgo.get(algo), K, candidates.size(), itemCategories);
            Entities.RecEvalReport r = new Entities.RecEvalReport();
            r.setBatchId(batchId);
            r.setAlgorithm(algo);
            r.setK(K);
            r.setParams(paramsJson);
            r.setDatasetStart(t0);
            r.setDatasetEnd(t1);
            r.setSampleUsers(n);
            r.setPrecisionAtK(dec(m.precision()));
            r.setRecallAtK(dec(m.recall()));
            r.setNdcgAtK(dec(m.ndcg()));
            r.setCoverage(dec(m.coverage()));
            r.setDiversity(dec(m.diversity()));
            r.setCreatedBy(adminId);
            r.setCreatedAt(now);
            reports.add(r);
        }
        tx.executeWithoutResult(status -> reports.forEach(reportMapper::insert));
        List<Long> reportIds = reports.stream().map(Entities.RecEvalReport::getId).toList();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("batchId", batchId);
        result.put("reportIds", reportIds);
        result.put("sampleUsers", n);
        result.put("candidateCount", candidates.size());
        result.put("algorithms", ALGORITHMS);
        return result;
    }

    private List<Long> topByScore(List<ProductFeature> pool, java.util.function.ToDoubleFunction<ProductFeature> scorer) {
        List<ProductFeature> sorted = new ArrayList<>(pool);
        sorted.sort((a, b) -> {
            int c = Double.compare(scorer.applyAsDouble(b), scorer.applyAsDouble(a));
            return c != 0 ? c : Long.compare(a.id(), b.id());
        });
        List<Long> ids = new ArrayList<>();
        for (int i = 0; i < Math.min(K, sorted.size()); i++) ids.add(sorted.get(i).id());
        return ids;
    }

    private List<Long> topByNeighbor(List<ProductFeature> pool, Map<Long, Double> userWeights,
                                     Map<Long, Map<Long, Double>> neighbors) {
        Map<Long, Double> scores = new HashMap<>();
        for (Map.Entry<Long, Double> uw : userWeights.entrySet()) {
            Map<Long, Double> nb = neighbors.get(uw.getKey());
            if (nb == null) continue;
            for (Map.Entry<Long, Double> e : nb.entrySet()) scores.merge(e.getKey(), uw.getValue() * e.getValue(), Double::sum);
        }
        List<ProductFeature> sorted = new ArrayList<>(pool);
        sorted.sort((a, b) -> {
            int c = Double.compare(scores.getOrDefault(b.id(), 0.0), scores.getOrDefault(a.id(), 0.0));
            return c != 0 ? c : Long.compare(a.id(), b.id());
        });
        List<Long> ids = new ArrayList<>();
        for (int i = 0; i < Math.min(K, sorted.size()); i++) ids.add(sorted.get(i).id());
        return ids;
    }

    private BigDecimal dec(double v) {
        return BigDecimal.valueOf(v).setScale(6, RoundingMode.HALF_UP);
    }
}
