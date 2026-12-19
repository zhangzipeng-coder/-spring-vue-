package com.shiguang.mall.recommend;

import com.shiguang.mall.recommend.RecModels.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 特征与相似度纯函数测试：bigram、TF-IDF 余弦、内容相似度、ItemCF 公式与 topK 截断。
 */
class FeatureEngineTest {
    private static ProductFeature product(long id, long categoryId, long parentId, String brand, List<String> tags,
                                          double price, String name, String subtitle) {
        return new ProductFeature(id, categoryId, parentId, "分类" + categoryId, brand, tags, price, name, subtitle,
                LocalDateTime.of(2026, 1, 1, 0, 0), 10, 100, "", BigDecimal.valueOf(price), BigDecimal.valueOf(4.5), 2);
    }

    private static Similarity simCfg(int topK, int minCooccur, double shrinkage) {
        return new Similarity(topK, minCooccur, shrinkage, 0.6, 0.4);
    }

    @Test
    void bigramsCountsAdjacentPairsWithinAlphanumericRuns() {
        Map<String, Integer> bg = FeatureEngine.bigrams("蓝牙 蓝牙，ab");
        assertEquals(2, bg.get("蓝牙"));
        assertEquals(1, bg.get("ab"));
        assertEquals(2, bg.size());
        assertTrue(FeatureEngine.bigrams("，。！").isEmpty());
        assertTrue(FeatureEngine.bigrams(null).isEmpty());
    }

    @Test
    void textVectorCosineIsOneForSimilarTextAndZeroForDisjoint() {
        ProductFeature a = product(1, 11, 1, "甲", List.of("降噪", "蓝牙"), 100, "降噪蓝牙耳机", "通勤安静");
        ProductFeature b = product(2, 11, 1, "甲", List.of("降噪", "蓝牙"), 100, "降噪蓝牙耳机", "通勤安静");
        ProductFeature c = product(3, 12, 1, "乙", List.of("茶叶"), 300, "龙井绿茶", "清香鲜爽");
        Map<Long, Map<String, Double>> vecs = FeatureEngine.buildTextVectors(List.of(a, b, c));
        assertEquals(1.0, FeatureEngine.cosine(vecs.get(1L), vecs.get(2L)), 1e-9);
        assertEquals(0.0, FeatureEngine.cosine(vecs.get(1L), vecs.get(3L)), 1e-9);
        double norm = 0;
        for (double v : vecs.get(1L).values()) norm += v * v;
        assertEquals(1.0, Math.sqrt(norm), 1e-9);
    }

    @Test
    void contentScoreCombinesCategoryBrandTagsPriceAndText() {
        ProductFeature a = product(1, 11, 1, "声屿", List.of("降噪", "蓝牙"), 200, "蓝牙耳机", "通勤");
        ProductFeature same = product(2, 11, 1, "声屿", List.of("降噪", "蓝牙"), 200, "蓝牙耳机", "通勤");
        double full = FeatureEngine.contentScore(a, same, 1.0);
        assertEquals(0.30 + 0.15 + 0.25 + 0.10 + 0.20, full, 1e-9);

        ProductFeature sibling = product(3, 12, 1, "声屿", List.of("降噪"), 300, "蓝牙音箱", "桌面");
        double siblingScore = FeatureEngine.contentScore(a, sibling, 0.0);
        // 同父分类 0.5*0.30 + 同品牌 0.15 + Jaccard 1/2*0.25 + 价格接近 1-100/300
        assertEquals(0.30 * 0.5 + 0.15 + 0.25 * 0.5 + 0.10 * (1.0 - 100.0 / 300.0), siblingScore, 1e-9);

        ProductFeature other = product(4, 20, 2, "别家", List.of("运动"), 600, "哑铃", "家用");
        // 类目/品牌/标签/文本均不相关，仅价格接近度贡献：1 - |200-600|/600 = 1/3
        assertEquals(0.10 * (1.0 - 400.0 / 600.0), FeatureEngine.contentScore(a, other, 0.0), 1e-9);
    }

    @Test
    void itemCfFollowsCosineWithShrinkageAndMinCooccur() {
        // 商品 1、2 被用户 10、11 共同交互；商品 3 只与商品 1 有 1 个共同用户（低于 minCooccur=2）
        List<UserItemWeight> rows = List.of(
                new UserItemWeight(10, 1, 1.0), new UserItemWeight(10, 2, 2.0), new UserItemWeight(10, 3, 1.0),
                new UserItemWeight(11, 1, 3.0), new UserItemWeight(11, 2, 2.0),
                new UserItemWeight(12, 3, 5.0));
        Set<Long> candidates = Set.of(1L, 2L, 3L);
        Map<Long, Map<Long, Double>> cf = FeatureEngine.buildItemCf(rows, candidates, simCfg(10, 2, 1.0));
        double dot = 1.0 * 2.0 + 3.0 * 2.0;
        double n1 = Math.sqrt(1.0 * 1.0 + 3.0 * 3.0);
        double n2 = Math.sqrt(2.0 * 2.0 + 2.0 * 2.0);
        double expected = dot / (n1 * n2 + 1.0);
        assertEquals(expected, cf.get(1L).get(2L), 1e-9);
        assertEquals(expected, cf.get(2L).get(1L), 1e-9);
        assertFalse(cf.getOrDefault(1L, Map.of()).containsKey(3L));
        assertFalse(cf.getOrDefault(2L, Map.of()).containsKey(3L));

        // 降低最小共现次数后商品 3 成为邻居；提高收缩系数后相似度下降
        Map<Long, Map<Long, Double>> loose = FeatureEngine.buildItemCf(rows, candidates, simCfg(10, 1, 1.0));
        assertTrue(loose.get(1L).containsKey(3L));
        Map<Long, Map<Long, Double>> shrunk = FeatureEngine.buildItemCf(rows, candidates, simCfg(10, 2, 5.0));
        assertTrue(shrunk.get(1L).get(2L) < expected);
        assertEquals(dot / (n1 * n2 + 5.0), shrunk.get(1L).get(2L), 1e-9);
    }

    @Test
    void itemCfKeepsTopKNeighborsAndIgnoresNonCandidates() {
        List<UserItemWeight> rows = new ArrayList<>();
        // 商品 1 与 2..6 均共同出现 2 个用户，权重各不相同
        for (int item = 2; item <= 6; item++) {
            rows.add(new UserItemWeight(20, item, item));
            rows.add(new UserItemWeight(21, item, 1.0));
        }
        rows.add(new UserItemWeight(20, 1, 1.0));
        rows.add(new UserItemWeight(21, 1, 1.0));
        rows.add(new UserItemWeight(30, 1, 1.0));
        rows.add(new UserItemWeight(30, 99, 100.0)); // 99 不在候选集
        Map<Long, Map<Long, Double>> cf = FeatureEngine.buildItemCf(rows, Set.of(1L, 2L, 3L, 4L, 5L, 6L), simCfg(2, 2, 1.0));
        assertEquals(2, cf.get(1L).size());
        assertFalse(cf.get(1L).containsKey(99L));
        // 按余弦收缩公式 sim=(k+1)/(sqrt(3)*sqrt(k^2+1)+1) 降序：item=3 最高，其次 item=2
        List<Long> neighbors = new ArrayList<>(cf.get(1L).keySet());
        assertEquals(3L, neighbors.get(0));
        assertTrue(neighbors.contains(2L));
    }

    @Test
    void contentNeighborsExcludeSelfAndRespectTopK() {
        ProductFeature a = product(1, 11, 1, "甲", List.of("降噪"), 100, "蓝牙耳机", "通勤");
        ProductFeature b = product(2, 11, 1, "甲", List.of("降噪"), 100, "蓝牙耳机", "通勤");
        ProductFeature c = product(3, 12, 1, "甲", List.of("降噪"), 120, "蓝牙音箱", "桌面");
        ProductFeature d = product(4, 21, 2, "乙", List.of("运动"), 500, "哑铃", "健身");
        Map<Long, Map<Long, Double>> neighbors = FeatureEngine.buildContentNeighbors(List.of(a, b, c, d), simCfg(1, 2, 1.0));
        assertFalse(neighbors.get(1L).containsKey(1L));
        assertEquals(1, neighbors.get(1L).size());
        assertEquals(2L, new ArrayList<>(neighbors.get(1L).keySet()).get(0));
        assertTrue(neighbors.get(1L).get(2L) > neighbors.get(1L).getOrDefault(3L, 0.0));
    }
}
