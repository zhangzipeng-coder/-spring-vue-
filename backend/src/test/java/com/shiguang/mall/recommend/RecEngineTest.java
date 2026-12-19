package com.shiguang.mall.recommend;

import com.shiguang.mall.recommend.RecModels.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 推荐核心纯函数测试：阶段判定、归一化与权重分摊、四场景过滤、多样性重排、探索位与理由映射。
 */
class RecEngineTest {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 6, 1, 12, 0);

    private static ProductFeature product(long id, long categoryId, String brand, List<String> tags, double price) {
        return product(id, categoryId, 1L, brand, tags, price, NOW.minusDays(100), 5);
    }

    private static ProductFeature product(long id, long categoryId, long parentCategoryId, String brand, List<String> tags,
                                          double price, LocalDateTime createdAt, int sales) {
        return new ProductFeature(id, categoryId, parentCategoryId, "分类" + categoryId, brand, tags, price,
                "商品" + id, "副标题" + id, createdAt, sales, 100, "", BigDecimal.valueOf(price),
                BigDecimal.valueOf(4.5), 3);
    }

    private static RecConfigPayload config(ChannelWeights cold, ChannelWeights sparse, ChannelWeights mature, Params params) {
        return new RecConfigPayload(new StageWeights(cold, sparse, mature), RecConfigPayload.defaults().behaviorWeights(), params);
    }

    private static Params params(double maxPerCategoryRatio, int maxConsecutive, double exploreRatio, int newDays, int minPageSize) {
        return new Params(30, 9, 10, new Suppress(30, 30), new Diversity(maxPerCategoryRatio, maxConsecutive),
                new Exploration(exploreRatio, newDays, minPageSize), new Similarity(50, 2, 1.0, 0.6, 0.4));
    }

    private static RecConfigPayload hotOnly(double exploreRatio, int minPageSize) {
        ChannelWeights hot = new ChannelWeights(0, 0, 0, 1);
        return config(hot, hot, hot, params(0.5, 2, exploreRatio, 14, minPageSize));
    }

    private static class CtxBuilder {
        String scene = "HOME_FEED";
        int size = 5;
        RecConfigPayload config = RecConfigPayload.defaults();
        List<ProductFeature> sellable = List.of();
        Map<Long, Map<Long, SimScores>> similarities = Map.of();
        Map<Long, Double> hot = Map.of();
        Map<Long, Double> seeds = Map.of();
        Long contextProductId;
        Map<Long, Integer> cart = Map.of();
        Map<Long, Integer> cartSeed = Map.of();
        Set<Long> purchased = Set.of();
        Set<Long> disliked = Set.of();
        boolean excludePurchased = true;
        HardFilter hardFilter = HardFilter.none();
        boolean diversify = true;
        boolean explore = true;
        UserProfileData profile;
        ExplicitPref explicit;
        int behaviors;

        CtxBuilder scene(String v) { scene = v; return this; }
        CtxBuilder size(int v) { size = v; return this; }
        CtxBuilder config(RecConfigPayload v) { config = v; return this; }
        CtxBuilder sellable(ProductFeature... v) { sellable = List.of(v); return this; }
        CtxBuilder similarities(Map<Long, Map<Long, SimScores>> v) { similarities = v; return this; }
        CtxBuilder hot(Map<Long, Double> v) { hot = v; return this; }
        CtxBuilder seeds(Map<Long, Double> v) { seeds = v; return this; }
        CtxBuilder contextProductId(Long v) { contextProductId = v; return this; }
        CtxBuilder cart(Map<Long, Integer> qty) { cart = qty; cartSeed = qty; return this; }
        CtxBuilder purchased(Long... ids) { purchased = new HashSet<>(Arrays.asList(ids)); return this; }
        CtxBuilder disliked(Long... ids) { disliked = new HashSet<>(Arrays.asList(ids)); return this; }
        CtxBuilder excludePurchased(boolean v) { excludePurchased = v; return this; }
        CtxBuilder hardFilter(HardFilter v) { hardFilter = v; return this; }
        CtxBuilder diversify(boolean v) { diversify = v; return this; }
        CtxBuilder explore(boolean v) { explore = v; return this; }
        CtxBuilder profile(UserProfileData v) { profile = v; return this; }
        CtxBuilder explicit(ExplicitPref v) { explicit = v; return this; }
        CtxBuilder behaviors(int v) { behaviors = v; return this; }

        RecContext build() {
            return new RecContext(scene, size, config, sellable, similarities, hot, seeds, contextProductId,
                    cart, cartSeed, purchased, disliked, excludePurchased, hardFilter, diversify, explore, NOW,
                    profile, explicit, behaviors);
        }
    }

    private static CtxBuilder ctx() { return new CtxBuilder(); }

    private static Map<Long, Double> map(Object... pairs) {
        Map<Long, Double> m = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) m.put(((Number) pairs[i]).longValue(), ((Number) pairs[i + 1]).doubleValue());
        return m;
    }

    private static Map<Long, Integer> qty(Object... pairs) {
        Map<Long, Integer> m = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) m.put(((Number) pairs[i]).longValue(), ((Number) pairs[i + 1]).intValue());
        return m;
    }

    @Test
    void stageBoundariesFollowSparseMax() {
        Params p = RecModelsDefaults.params();
        assertEquals("COLD", RecEngine.stageOf(0, p));
        assertEquals("SPARSE", RecEngine.stageOf(1, p));
        assertEquals("SPARSE", RecEngine.stageOf(9, p));
        assertEquals("MATURE", RecEngine.stageOf(10, p));
    }

    @Test
    void reasonTextCoversAllCodesAndUnknownFallback() {
        assertEquals("基于相似商品为你推荐", RecEngine.reasonText("SIMILAR_BEHAVIOR"));
        assertEquals("买了又买的好物", RecEngine.reasonText("CART_COOCCUR"));
        assertEquals("与你近期喜欢的商品相似", RecEngine.reasonText("CONTENT_SIMILAR"));
        assertEquals("根据你选择的偏好推荐", RecEngine.reasonText("COLD_START_PREF"));
        assertEquals("符合你的偏好分类", RecEngine.reasonText("PREFERENCE_CATEGORY"));
        assertEquals("同类热销", RecEngine.reasonText("HOT_CATEGORY"));
        assertEquals("大家都在买", RecEngine.reasonText("HOT_GLOBAL"));
        assertEquals("发现新品", RecEngine.reasonText("NEW_EXPLORE"));
        assertEquals("符合你的需求筛选条件", RecEngine.reasonText("AI_FILTER"));
        assertEquals("为你推荐", RecEngine.reasonText("SOMETHING_ELSE"));
    }

    @Test
    void normalizationAndWeightRedistributionOverAvailableChannels() {
        ProductFeature p1 = product(1, 11, "甲", List.of("a"), 100);
        ProductFeature p2 = product(2, 12, "乙", List.of("b"), 200);
        ProductFeature p3 = product(3, 13, "丙", List.of("c"), 300);
        Map<Long, Map<Long, SimScores>> similarities = new HashMap<>();
        similarities.put(10L, new LinkedHashMap<>());
        similarities.get(10L).put(1L, new SimScores(0.5, 0));
        similarities.get(10L).put(2L, new SimScores(1.0, 0));
        RecConfigPayload cfg = config(
                new ChannelWeights(0, 0, 0.55, 0.45),
                new ChannelWeights(0.25, 0.20, 0.30, 0.25),
                new ChannelWeights(0.40, 0.20, 0.20, 0.20),
                params(0.4, 2, 0.1, 14, 8));
        List<RecCandidate> result = RecEngine.recommend(ctx()
                .sellable(p1, p2, p3).config(cfg).behaviors(30).seeds(map(10, 1.0)).hot(map(2, 50, 3, 100))
                .similarities(similarities).build());

        assertEquals(List.of(2L, 3L, 1L), result.stream().map(c -> c.product().id()).toList());
        // 可用通道仅 itemcf(.40) 与 hot(.20)，按 2:1 重新分摊权重
        RecCandidate first = result.get(0);
        assertEquals(2.0 / 3.0 * 1.0 + 1.0 / 3.0 * 0.5, first.finalScore(), 1e-9);
        assertEquals(List.of("itemcf", "hot"), first.recallSources());
        assertEquals(2.0 / 3.0, first.contributions().get("itemcf"), 1e-9);
        assertEquals(1.0 / 6.0, first.contributions().get("hot"), 1e-9);
        assertEquals("SIMILAR_BEHAVIOR", first.reasonCode());
        assertEquals("基于相似商品为你推荐", first.reasonText());
        // 3 与 1 同分时按热度分排序；热度通道为主的理由为 HOT_GLOBAL
        assertEquals(1.0 / 3.0, result.get(1).finalScore(), 1e-9);
        assertEquals("HOT_GLOBAL", result.get(1).reasonCode());
        assertEquals(2.0 / 3.0 * 0.5, result.get(2).finalScore(), 1e-9);
    }

    @Test
    void productSimilarUsesOnlyContextSeedAndExcludesCurrentProduct() {
        ProductFeature p1 = product(1, 11, "甲", List.of("a"), 100);
        ProductFeature p2 = product(2, 11, "甲", List.of("a"), 120);
        ProductFeature p3 = product(3, 12, "乙", List.of("b"), 200);
        Map<Long, Map<Long, SimScores>> similarities = new HashMap<>();
        similarities.put(1L, Map.of(2L, new SimScores(0.8, 0.2)));
        similarities.put(9L, Map.of(3L, new SimScores(1.0, 1.0)));
        // 历史种子 9 在 PRODUCT_SIMILAR 场景不参与召回；上下文商品自身被过滤
        List<RecCandidate> result = RecEngine.recommend(ctx().scene("PRODUCT_SIMILAR").contextProductId(1L)
                .size(5).behaviors(0).seeds(map(9, 5.0)).similarities(similarities).sellable(p1, p2, p3).build());

        assertEquals(List.of(2L), result.stream().map(c -> c.product().id()).toList());
        assertEquals(1.0, result.get(0).finalScore(), 1e-9);
        assertEquals(List.of("itemcf", "content"), result.get(0).recallSources());
        assertEquals("SIMILAR_BEHAVIOR", result.get(0).reasonCode());
        assertFalse(result.get(0).explored());
    }

    @Test
    void cartRelatedFiltersOwnCartProductsAndBoostsByQuantity() {
        ProductFeature p1 = product(1, 11, "甲", List.of("a"), 100);
        ProductFeature p2 = product(2, 11, "甲", List.of("a"), 100);
        ProductFeature p3 = product(3, 12, "乙", List.of("b"), 100);
        ProductFeature p4 = product(4, 12, "乙", List.of("b"), 100);
        ProductFeature p5 = product(5, 13, "丙", List.of("c"), 100);
        Map<Long, Map<Long, SimScores>> similarities = new HashMap<>();
        similarities.put(1L, Map.of(3L, new SimScores(0.5, 0)));
        similarities.put(2L, Map.of(3L, new SimScores(0.5, 0), 5L, new SimScores(1.0, 0)));
        List<RecCandidate> result = RecEngine.recommend(ctx().scene("CART_RELATED").size(5).behaviors(5)
                .cart(qty(1, 1, 2, 2)).similarities(similarities).sellable(p1, p2, p3, p4, p5).build());

        assertEquals(List.of(5L, 3L), result.stream().map(c -> c.product().id()).toList());
        double w2 = 1.0 + 0.2 * Math.log(3);
        double w1 = 1.0 + 0.2 * Math.log(2);
        double max = w2;
        double p3Score = 0.5 * (w1 + w2) / max;
        assertEquals(1.0, result.get(0).finalScore(), 1e-9);
        assertEquals(p3Score, result.get(1).finalScore(), 1e-9);
        assertEquals("CART_COOCCUR", result.get(0).reasonCode());
        assertEquals("CART_COOCCUR", result.get(1).reasonCode());
        assertTrue(result.stream().noneMatch(c -> c.product().id() == 1 || c.product().id() == 2));
    }

    @Test
    void aiChatAppliesHardFilterAndHonorsExcludePurchased() {
        ProductFeature p1 = product(1, 10, 1L, "甲", List.of("降噪", "蓝牙"), 100, NOW.minusDays(100), 5);
        ProductFeature p2 = product(2, 11, 1L, "乙", List.of("降噪"), 200, NOW.minusDays(100), 5);
        ProductFeature p3 = product(3, 20, 2L, "丙", List.of("降噪"), 150, NOW.minusDays(100), 5);
        ProductFeature p4 = product(4, 10, 1L, "丁", List.of("降噪"), 300, NOW.minusDays(100), 5);
        ProductFeature p5 = product(5, 10, 1L, "戊", List.of("运动"), 100, NOW.minusDays(100), 5);
        HardFilter hf = new HardFilter(1L, null, 250.0, Set.of("降噪"));
        Map<Long, Double> hot = map(1, 100, 2, 90, 3, 80, 4, 70, 5, 60);

        List<RecCandidate> exclude = RecEngine.recommend(ctx().scene("AI_CHAT").size(5).behaviors(30)
                .purchased(1L).excludePurchased(true).hardFilter(hf).hot(hot).sellable(p1, p2, p3, p4, p5).build());
        assertEquals(List.of(2L), exclude.stream().map(c -> c.product().id()).toList());
        assertEquals("AI_FILTER", exclude.get(0).reasonCode());
        assertEquals("符合你的需求筛选条件", exclude.get(0).reasonText());

        List<RecCandidate> include = RecEngine.recommend(ctx().scene("AI_CHAT").size(5).behaviors(30)
                .purchased(1L).excludePurchased(false).hardFilter(hf).hot(hot).sellable(p1, p2, p3, p4, p5).build());
        assertEquals(List.of(1L, 2L), include.stream().map(c -> c.product().id()).toList());
    }

    @Test
    void homeFeedFiltersPurchasedAndDislikedProducts() {
        ProductFeature p1 = product(1, 11, "甲", List.of("a"), 100);
        ProductFeature p2 = product(2, 12, "乙", List.of("b"), 200);
        ProductFeature p3 = product(3, 13, "丙", List.of("c"), 300);
        List<RecCandidate> result = RecEngine.recommend(ctx().size(5).behaviors(30).config(hotOnly(0, 8))
                .purchased(1L).disliked(2L).hot(map(1, 100, 2, 90, 3, 80)).sellable(p1, p2, p3).build());
        assertEquals(List.of(3L), result.stream().map(c -> c.product().id()).toList());
    }

    @Test
    void diversityLimitsCategoryShareAndConsecutiveCategories() {
        ProductFeature p1 = product(1, 1, "a", List.of("x"), 100);
        ProductFeature p2 = product(2, 1, "a", List.of("x"), 100);
        ProductFeature p3 = product(3, 1, "a", List.of("x"), 100);
        ProductFeature p4 = product(4, 2, "b", List.of("x"), 100);
        ProductFeature p5 = product(5, 2, "b", List.of("x"), 100);
        ProductFeature p6 = product(6, 3, "c", List.of("x"), 100);
        Map<Long, Double> hot = map(1, 100, 2, 95, 3, 90, 4, 80, 5, 70, 6, 60);

        // 单分类占比上限 0.5（4 个位置每类最多 2 个）+ 同分类最大连续 1
        RecConfigPayload cfgA = config(new ChannelWeights(0, 0, 0, 1), new ChannelWeights(0, 0, 0, 1),
                new ChannelWeights(0, 0, 0, 1), params(0.5, 1, 0.1, 14, 8));
        List<RecCandidate> a = RecEngine.recommend(ctx().size(4).behaviors(30).config(cfgA).hot(hot)
                .sellable(p1, p2, p3, p4, p5, p6).build());
        assertEquals(List.of(1L, 4L, 6L, 2L), a.stream().map(c -> c.product().id()).toList());

        // 同分类最大连续 2 时不再跳过第 2 个同类商品，但仍受占比上限约束
        RecConfigPayload cfgB = config(new ChannelWeights(0, 0, 0, 1), new ChannelWeights(0, 0, 0, 1),
                new ChannelWeights(0, 0, 0, 1), params(0.5, 2, 0.1, 14, 8));
        List<RecCandidate> b = RecEngine.recommend(ctx().size(4).behaviors(30).config(cfgB).hot(hot)
                .sellable(p1, p2, p3, p4, p5, p6).build());
        assertEquals(List.of(1L, 2L, 4L, 5L), b.stream().map(c -> c.product().id()).toList());
    }

    @Test
    void explorationSlotOnlyFillsNewZeroSalesProductsWhenPageLargeEnough() {
        ProductFeature p1 = product(1, 11, "a", List.of("x"), 100);
        ProductFeature p2 = product(2, 12, "a", List.of("x"), 100);
        ProductFeature p3 = product(3, 13, "a", List.of("x"), 100);
        ProductFeature p4 = product(4, 14, "a", List.of("x"), 100);
        ProductFeature p5 = product(5, 15, "a", List.of("x"), 100);
        ProductFeature fresh = product(6, 16, 1L, "a", List.of("x"), 100, NOW.minusDays(2), 0);
        ProductFeature oldZero = product(7, 17, 1L, "a", List.of("x"), 100, NOW.minusDays(30), 0);
        Map<Long, Double> hot = map(1, 100, 2, 90, 3, 80, 4, 70, 5, 60, 6, 10, 7, 50);
        RecConfigPayload cfg = hotOnly(0.2, 5);

        List<RecCandidate> result = RecEngine.recommend(ctx().size(5).behaviors(30).config(cfg).hot(hot)
                .sellable(p1, p2, p3, p4, p5, fresh, oldZero).build());
        assertEquals(List.of(1L, 2L, 3L, 4L, 6L), result.stream().map(c -> c.product().id()).toList());
        RecCandidate last = result.get(4);
        assertTrue(last.explored());
        assertEquals("NEW_EXPLORE", last.reasonCode());
        assertEquals("发现新品", last.reasonText());

        // 常规结果不足以填满一页（minPageSize=5，size=4）时不追加探索位
        List<RecCandidate> smallPage = RecEngine.recommend(ctx().size(4).behaviors(30).config(cfg).hot(hot)
                .sellable(p1, p2, p3, p4, p5, fresh, oldZero).build());
        assertEquals(List.of(1L, 2L, 3L, 4L), smallPage.stream().map(c -> c.product().id()).toList());
        assertTrue(smallPage.stream().noneMatch(RecCandidate::explored));
    }

    @Test
    void fallbackReturnsFilteredSellableWithHotReasonWhenAllChannelsEmpty() {
        ProductFeature p1 = product(1, 10, "甲", List.of("a"), 100);
        ProductFeature p2 = product(2, 20, "乙", List.of("b"), 200);
        List<RecCandidate> result = RecEngine.recommend(ctx().size(5).behaviors(0)
                .purchased(3L).sellable(p1, p2).build());
        assertEquals(List.of(1L, 2L), result.stream().map(c -> c.product().id()).toList());
        assertEquals(0.0, result.get(0).finalScore(), 1e-9);
        assertEquals("HOT_GLOBAL", result.get(0).reasonCode());
        assertEquals("HOT_GLOBAL", result.get(1).reasonCode());
        assertEquals(List.of("hot"), result.get(0).recallSources());
    }

    @Test
    void coldStartPreferenceChannelAndReasonMapping() {
        ProductFeature p1 = product(1, 10, "甲", List.of("降噪"), 100);
        ProductFeature p2 = product(2, 20, "乙", List.of("降噪"), 500);
        ProductFeature p3 = product(3, 10, "丙", List.of("运动"), 300);
        ExplicitPref pref = new ExplicitPref(Set.of(10L), 50.0, 350.0, Set.of("降噪"));
        RecConfigPayload cfg = config(
                new ChannelWeights(0, 0, 0.55, 0.45),
                new ChannelWeights(0.25, 0.20, 0.30, 0.25),
                new ChannelWeights(0.40, 0.25, 0.20, 0.15),
                params(0.4, 2, 0.1, 14, 8));
        List<RecCandidate> result = RecEngine.recommend(ctx().size(3).behaviors(0).config(cfg).explicit(pref)
                .hot(map(1, 10, 2, 20, 3, 30)).sellable(p1, p2, p3).build());

        assertEquals(List.of(3L, 1L, 2L), result.stream().map(c -> c.product().id()).toList());
        RecCandidate p1c = result.stream().filter(c -> c.product().id() == 1L).findFirst().orElseThrow();
        assertEquals("COLD_START_PREF", p1c.reasonCode());
        assertEquals(0.55 + 0.45 * (10.0 / 30.0), p1c.finalScore(), 1e-9);
        assertEquals(3.0 / 4.0 * 0.55 + 0.45, result.get(0).finalScore(), 1e-9);
        assertEquals("HOT_CATEGORY", result.get(0).reasonCode());
        assertEquals("HOT_GLOBAL", result.get(2).reasonCode());
    }
}

/** 测试用默认参数，避免重复构造。 */
class RecModelsDefaults {
    static Params params() {
        return new Params(30, 9, 10, new Suppress(30, 30), new Diversity(0.4, 2),
                new Exploration(0.1, 14, 8), new Similarity(50, 2, 1.0, 0.6, 0.4));
    }
}
