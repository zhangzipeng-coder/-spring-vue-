package com.shiguang.mall.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.shiguang.mall.common.BizException;
import com.shiguang.mall.common.JsonUtils;
import com.shiguang.mall.common.PageResult;
import com.shiguang.mall.entity.Entities;
import com.shiguang.mall.mapper.RecConfigMapper;
import com.shiguang.mall.recommend.RecModels.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Service
public class RecConfigService {
    private static final List<String> STAGES = List.of("COLD", "SPARSE", "MATURE");
    private static final List<String> CHANNELS = List.of("itemcf", "content", "preference", "hot");
    private static final List<String> BEHAVIORS = List.of("CLICK", "VIEW", "FAVORITE", "CART", "PURCHASE", "REVIEW");

    private final RecConfigMapper configMapper;
    private final TransactionTemplate tx;
    private final Object lock = new Object();
    private final Cache<String, ActiveConfig> activeCache = Caffeine.newBuilder().maximumSize(4).expireAfterWrite(30, TimeUnit.MINUTES).build();

    public RecConfigService(RecConfigMapper configMapper, TransactionTemplate tx) {
        this.configMapper = configMapper;
        this.tx = tx;
    }

    public record ActiveConfig(Entities.RecConfig entity, RecConfigPayload payload) {}

    public ActiveConfig getActive() {
        return activeCache.get("active", k -> loadActive());
    }

    public void evictCache() {
        activeCache.invalidateAll();
    }

    private ActiveConfig loadActive() {
        Entities.RecConfig entity = configMapper.selectOne(Wrappers.<Entities.RecConfig>lambdaQuery()
                .eq(Entities.RecConfig::getStatus, "ACTIVE").orderByDesc(Entities.RecConfig::getVersionNo).last("LIMIT 1"));
        if (entity == null) {
            return new ActiveConfig(null, RecConfigPayload.defaults());
        }
        return new ActiveConfig(entity, parseStored(entity));
    }

    public RecConfigPayload parseStored(Entities.RecConfig entity) {
        try {
            StageWeights sw = JsonUtils.parse(entity.getWeights(), StageWeights.class);
            Map<String, Double> bw = JsonUtils.parse(entity.getBehaviorWeights(), new TypeReference<Map<String, Double>>() {});
            Params params = JsonUtils.parse(entity.getParams(), Params.class);
            if (sw == null || bw == null || params == null) throw new IllegalStateException("empty");
            return new RecConfigPayload(sw, bw, params);
        } catch (Exception e) {
            return RecConfigPayload.defaults();
        }
    }

    public PageResult<Map<String, Object>> list(Integer page, Integer size) {
        int p = PageResult.normalizePage(page);
        int s = PageResult.normalizeSize(size, 10);
        Page<Entities.RecConfig> mp = new Page<>(p, s);
        IPage<Entities.RecConfig> result = configMapper.selectPage(mp, Wrappers.<Entities.RecConfig>lambdaQuery().orderByDesc(Entities.RecConfig::getVersionNo));
        List<Map<String, Object>> list = new ArrayList<>();
        for (Entities.RecConfig c : result.getRecords()) list.add(view(c));
        return new PageResult<>(list, result.getTotal(), p, s);
    }

    public Map<String, Object> view(Entities.RecConfig c) {
        RecConfigPayload payload = parseStored(c);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("versionNo", c.getVersionNo());
        m.put("status", c.getStatus());
        m.put("stageWeights", payload.stageWeights());
        m.put("behaviorWeights", payload.behaviorWeights());
        m.put("params", payload.params());
        m.put("createdBy", c.getCreatedBy());
        m.put("createdAt", c.getCreatedAt());
        m.put("activatedAt", c.getActivatedAt());
        return m;
    }

    public Map<String, Object> create(JsonNode root, Long adminId) {
        RecConfigPayload payload = validateAndParse(root);
        synchronized (lock) {
            return tx.execute(status -> {
                Entities.RecConfig current = configMapper.selectOne(Wrappers.<Entities.RecConfig>lambdaQuery()
                        .eq(Entities.RecConfig::getStatus, "ACTIVE").last("LIMIT 1"));
                if (current != null) {
                    configMapper.update(null, Wrappers.<Entities.RecConfig>lambdaUpdate()
                            .eq(Entities.RecConfig::getStatus, "ACTIVE").set(Entities.RecConfig::getStatus, "HISTORY"));
                }
                Entities.RecConfig latest = configMapper.selectOne(Wrappers.<Entities.RecConfig>lambdaQuery()
                        .orderByDesc(Entities.RecConfig::getVersionNo).last("LIMIT 1"));
                int next = latest == null ? 1 : latest.getVersionNo() + 1;
                LocalDateTime now = LocalDateTime.now();
                Entities.RecConfig c = new Entities.RecConfig();
                c.setVersionNo(next);
                c.setStatus("ACTIVE");
                c.setWeights(JsonUtils.toJson(payload.stageWeights()));
                c.setBehaviorWeights(JsonUtils.toJson(payload.behaviorWeights()));
                c.setParams(JsonUtils.toJson(payload.params()));
                c.setCreatedBy(adminId);
                c.setCreatedAt(now);
                c.setActivatedAt(now);
                configMapper.insert(c);
                evictCache();
                return view(c);
            });
        }
    }

    public Map<String, Object> rollback(Long targetId, Long adminId) {
        synchronized (lock) {
            return tx.execute(status -> {
                Entities.RecConfig target = configMapper.selectById(targetId);
                if (target == null) throw BizException.notFound("推荐配置版本不存在");
                configMapper.update(null, Wrappers.<Entities.RecConfig>lambdaUpdate()
                        .eq(Entities.RecConfig::getStatus, "ACTIVE").set(Entities.RecConfig::getStatus, "HISTORY"));
                Entities.RecConfig latest = configMapper.selectOne(Wrappers.<Entities.RecConfig>lambdaQuery()
                        .orderByDesc(Entities.RecConfig::getVersionNo).last("LIMIT 1"));
                int next = latest == null ? 1 : latest.getVersionNo() + 1;
                LocalDateTime now = LocalDateTime.now();
                Entities.RecConfig c = new Entities.RecConfig();
                c.setVersionNo(next);
                c.setStatus("ACTIVE");
                c.setWeights(target.getWeights());
                c.setBehaviorWeights(target.getBehaviorWeights());
                c.setParams(target.getParams());
                c.setCreatedBy(adminId);
                c.setCreatedAt(now);
                c.setActivatedAt(now);
                configMapper.insert(c);
                evictCache();
                return view(c);
            });
        }
    }

    public RecConfigPayload validateAndParse(JsonNode root) {
        try {
            if (root == null || !root.isObject()) throw invalid("请求体必须是 JSON 对象");
            JsonNode sw = root.get("stageWeights");
            JsonNode bw = root.get("behaviorWeights");
            JsonNode pa = root.get("params");
            if (sw == null || !sw.isObject()) throw invalid("stageWeights 必须是对象");
            if (bw == null || !bw.isObject()) throw invalid("behaviorWeights 必须是对象");
            if (pa == null || !pa.isObject()) throw invalid("params 必须是对象");
            Map<String, ChannelWeights> stageMap = new LinkedHashMap<>();
            for (String stage : STAGES) {
                JsonNode node = sw.get(stage);
                if (node == null || !node.isObject()) throw invalid("stageWeights." + stage + " 必须是对象");
                double[] vals = new double[4];
                for (int i = 0; i < CHANNELS.size(); i++) {
                    vals[i] = number(node, CHANNELS.get(i), "stageWeights." + stage);
                    if (vals[i] < 0) throw invalid("stageWeights." + stage + "." + CHANNELS.get(i) + " 不能为负数");
                }
                double sum = vals[0] + vals[1] + vals[2] + vals[3];
                if (Math.abs(sum - 1.0) > 0.0001) throw invalid("stageWeights." + stage + " 四个通道权重之和必须为 1");
                stageMap.put(stage, new ChannelWeights(vals[0], vals[1], vals[2], vals[3]));
            }
            Map<String, Double> behaviorWeights = new LinkedHashMap<>();
            for (String b : BEHAVIORS) {
                double v = number(bw, b, "behaviorWeights");
                if (v < 0.1 || v > 20) throw invalid("behaviorWeights." + b + " 必须位于 [0.1, 20]");
                behaviorWeights.put(b, v);
            }
            double halfLife = number(pa, "halfLifeDays", "params");
            if (halfLife < 1 || halfLife > 180) throw invalid("params.halfLifeDays 必须位于 [1, 180]");
            int sparseMax = integer(pa, "sparseMax", "params");
            if (sparseMax < 0 || sparseMax > 99) throw invalid("params.sparseMax 必须位于 [0, 99]");
            int matureMin = integer(pa, "matureMin", "params");
            if (matureMin != sparseMax + 1 || matureMin < 1 || matureMin > 100) throw invalid("params.matureMin 必须等于 sparseMax + 1");
            JsonNode sup = object(pa, "suppress", "params");
            int purchasedDays = integer(sup, "purchasedDays", "params.suppress");
            int dislikedDays = integer(sup, "dislikedDays", "params.suppress");
            if (purchasedDays < 1 || purchasedDays > 365 || dislikedDays < 1 || dislikedDays > 365) throw invalid("params.suppress 过滤天数必须位于 [1, 365]");
            JsonNode div = object(pa, "diversity", "params");
            double maxPerCat = number(div, "maxPerCategoryRatio", "params.diversity");
            if (!(maxPerCat > 0 && maxPerCat <= 1)) throw invalid("params.diversity.maxPerCategoryRatio 必须位于 (0, 1]");
            int maxConsec = integer(div, "maxConsecutiveSameCategory", "params.diversity");
            if (maxConsec < 1 || maxConsec > 10) throw invalid("params.diversity.maxConsecutiveSameCategory 必须位于 [1, 10]");
            JsonNode exp = object(pa, "exploration", "params");
            double ratio = number(exp, "ratio", "params.exploration");
            if (ratio < 0 || ratio > 0.5) throw invalid("params.exploration.ratio 必须位于 [0, 0.5]");
            int newDays = integer(exp, "newProductDays", "params.exploration");
            if (newDays < 1 || newDays > 90) throw invalid("params.exploration.newProductDays 必须位于 [1, 90]");
            int minPage = integer(exp, "minPageSize", "params.exploration");
            if (minPage < 1 || minPage > 20) throw invalid("params.exploration.minPageSize 必须位于 [1, 20]");
            JsonNode sim = object(pa, "similarity", "params");
            int topK = integer(sim, "topK", "params.similarity");
            if (topK < 10 || topK > 200) throw invalid("params.similarity.topK 必须位于 [10, 200]");
            int minCo = integer(sim, "minCooccur", "params.similarity");
            if (minCo < 1 || minCo > 20) throw invalid("params.similarity.minCooccur 必须位于 [1, 20]");
            double shrinkage = number(sim, "shrinkage", "params.similarity");
            if (shrinkage < 0.01 || shrinkage > 100) throw invalid("params.similarity.shrinkage 必须位于 [0.01, 100]");
            double iw = number(sim, "itemcfWeight", "params.similarity");
            double cw = number(sim, "contentWeight", "params.similarity");
            if (iw < 0 || iw > 1 || cw < 0 || cw > 1) throw invalid("params.similarity 权重必须位于 [0, 1]");
            if (Math.abs(iw + cw - 1.0) > 0.0001) throw invalid("params.similarity.itemcfWeight 与 contentWeight 之和必须为 1");
            StageWeights stageWeights = new StageWeights(stageMap.get("COLD"), stageMap.get("SPARSE"), stageMap.get("MATURE"));
            Params params = new Params(halfLife, sparseMax, matureMin, new Suppress(purchasedDays, dislikedDays),
                    new Diversity(maxPerCat, maxConsec), new Exploration(ratio, newDays, minPage),
                    new Similarity(topK, minCo, shrinkage, iw, cw));
            return new RecConfigPayload(stageWeights, behaviorWeights, params);
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw invalid("推荐配置格式不合法");
        }
    }

    private BizException invalid(String message) {
        return new BizException(org.springframework.http.HttpStatus.BAD_REQUEST, "REC_CONFIG_INVALID", message);
    }

    private JsonNode object(JsonNode parent, String field, String path) {
        JsonNode n = parent.get(field);
        if (n == null || !n.isObject()) throw invalid(path + "." + field + " 必须是对象");
        return n;
    }

    private double number(JsonNode parent, String field, String path) {
        JsonNode n = parent.get(field);
        if (n == null || !n.isNumber()) throw invalid(path + "." + field + " 必须是数字");
        double v = n.asDouble();
        if (Double.isNaN(v) || Double.isInfinite(v)) throw invalid(path + "." + field + " 不合法");
        return v;
    }

    private int integer(JsonNode parent, String field, String path) {
        JsonNode n = parent.get(field);
        if (n == null || !n.isIntegralNumber()) throw invalid(path + "." + field + " 必须是整数");
        long v = n.asLong();
        if (v < Integer.MIN_VALUE || v > Integer.MAX_VALUE) throw invalid(path + "." + field + " 超出范围");
        return (int) v;
    }
}
