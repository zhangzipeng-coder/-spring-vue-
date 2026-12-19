package com.shiguang.mall.recommend;

import com.shiguang.mall.entity.Entities;
import com.shiguang.mall.recommend.RecSignals.EffectiveEvent;
import com.shiguang.mall.recommend.RecSignals.ProfileResult;
import com.shiguang.mall.recommend.RecModels.ProductFeature;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 行为有效性、时间衰减、画像与阶段判定纯函数测试（4.2 / 4.3.5）。
 */
class RecSignalsTest {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 6, 1, 12, 0);
    private static final Map<String, Double> BASE = Map.of(
            "CLICK", 1.0, "VIEW", 1.5, "FAVORITE", 3.0, "CART", 4.0, "PURCHASE", 6.0, "REVIEW", 4.0);

    private static Entities.UserBehavior behavior(long id, long userId, long productId, String type, LocalDateTime at) {
        Entities.UserBehavior b = new Entities.UserBehavior();
        b.setId(id);
        b.setUserId(userId);
        b.setProductId(productId);
        b.setBehaviorType(type);
        b.setOccurredAt(at);
        return b;
    }

    private static ProductFeature product(long id, long categoryId, List<String> tags, double price) {
        return new ProductFeature(id, categoryId, 1L, "分类" + categoryId, "品牌", tags, price, "商品" + id, "", NOW.minusDays(30),
                0, 100, "", BigDecimal.valueOf(price), BigDecimal.valueOf(4.5), 0);
    }

    @Test
    void decayHalvesAtHalfLifeAndClampsFutureEvents() {
        assertEquals(3.0, RecSignals.decay(6.0, NOW.minusDays(30), NOW, 30), 1e-9);
        assertEquals(6.0, RecSignals.decay(6.0, NOW, NOW, 30), 1e-9);
        assertEquals(6.0, RecSignals.decay(6.0, NOW.plusDays(2), NOW, 30), 1e-9);
        assertEquals(6.0 * Math.pow(2.0, -0.5 / 24.0), RecSignals.decay(6.0, NOW.minusHours(12), NOW, 24), 1e-9);
    }

    @Test
    void effectiveEventsDropInvalidRowsAndDeduplicateClickViewAndPurchase() {
        LocalDateTime windowStart = NOW.minusDays(7);
        List<Entities.UserBehavior> rows = List.of(
                behavior(1, 10, 1, "CLICK", NOW.minusHours(3)),
                behavior(2, 10, 1, "CLICK", NOW.minusHours(2)),       // 同用户同商品同日 CLICK 去重
                behavior(3, 10, 1, "VIEW", NOW.minusHours(2)),        // VIEW 独立去重键，保留一次
                behavior(4, 10, 1, "VIEW", NOW.minusHours(1)),        // 重复 VIEW 去重
                behavior(5, 10, 2, "PURCHASE", NOW.minusSeconds(100)),
                behavior(6, 10, 2, "PURCHASE", NOW.minusSeconds(98)), // 同一 5 秒批次视为一次
                behavior(7, 10, 3, "PURCHASE", NOW.minusSeconds(10)),
                behavior(8, 10, 4, "DISLIKE", NOW.minusHours(1)),     // 非正向行为丢弃
                behavior(9, 10, 5, "CLICK", windowStart.minusSeconds(1)), // 窗口外丢弃
                behavior(10, 10, 6, "CLICK", NOW.plusHours(1))        // 未来行为丢弃
        );
        List<EffectiveEvent> events = RecSignals.effectiveEvents(rows, windowStart, NOW, BASE, 30.0);
        assertEquals(List.of("CLICK", "VIEW", "PURCHASE", "PURCHASE"), events.stream().map(EffectiveEvent::type).toList());
        assertEquals(List.of(1L, 1L, 2L, 3L), events.stream().map(EffectiveEvent::productId).toList());
        // 同批次 PURCHASE 只保留一次；更近的 PURCHASE 权重略高；VIEW 与 CLICK 各保留一次
        assertTrue(events.get(0).weight() <= 1.0 && events.get(0).weight() > 0.99);
        assertTrue(events.get(1).weight() > events.get(0).weight() && events.get(1).weight() <= 1.5);
        assertTrue(events.get(2).weight() <= 6.0 && events.get(2).weight() > 5.99);
        assertTrue(events.get(3).weight() > events.get(2).weight());
        Map<Long, Double> byProduct = RecSignals.productWeights(events);
        assertEquals(events.get(0).weight() + events.get(1).weight(), byProduct.get(1L), 1e-9);
        assertEquals(events.get(2).weight(), byProduct.get(2L), 1e-9);
        assertEquals(events.get(3).weight(), byProduct.get(3L), 1e-9);
        assertEquals(1, RecSignals.groupByUser(events).size());
        assertEquals(3, RecSignals.toUserItemWeights(events).size());
    }

    @Test
    void buildProfileNormalizesWeightsComputesWeightedPriceBandAndStage() {
        Map<Long, ProductFeature> products = Map.of(
                1L, product(1, 11, List.of("降噪", "蓝牙"), 100),
                2L, product(2, 11, List.of("降噪"), 300),
                3L, product(3, 12, List.of("茶叶"), 500));
        List<EffectiveEvent> events = List.of(
                new EffectiveEvent(10, 1, "VIEW", 3.0, NOW.minusDays(1), null, null),
                new EffectiveEvent(10, 2, "CART", 1.0, NOW.minusDays(2), null, null),
                new EffectiveEvent(10, 3, "PURCHASE", 1.0, NOW.minusDays(3), null, null));
        ProfileResult profile = RecSignals.buildProfile(events, products, 9, 10);
        assertEquals(3, profile.effectiveCount());
        assertEquals("SPARSE", profile.stage());
        assertEquals(1.0, profile.categoryWeights().values().stream().mapToDouble(Double::doubleValue).sum(), 1e-9);
        assertEquals(0.8, profile.categoryWeights().get(11L), 1e-9);
        assertEquals(0.2, profile.categoryWeights().get(12L), 1e-9);
        assertEquals(1.0, profile.tagWeights().values().stream().mapToDouble(Double::doubleValue).sum(), 1e-9);
        assertEquals(4.0 / 8.0, profile.tagWeights().get("降噪"), 1e-9);
        assertEquals(3.0 / 8.0, profile.tagWeights().get("蓝牙"), 1e-9);
        assertEquals("降噪", profile.tagWeights().keySet().iterator().next());
        // 加权价格：100(权重3)、300(权重1)、500(权重1)，总权重 5；25% 分位累计到 3 时命中 100，75% 分位命中 300
        assertEquals(100.0, profile.priceLow(), 1e-9);
        assertEquals(300.0, profile.priceHigh(), 1e-9);
        assertEquals(1, profile.viewCount());
        assertEquals(1, profile.cartCount());
        assertEquals(1, profile.purchaseCount());
        assertEquals(0, profile.favoriteCount());
        assertEquals(NOW.minusDays(1), profile.lastActiveAt());

        assertEquals("COLD", RecSignals.buildProfile(List.of(), products, 9, 10).stage());
        assertEquals("MATURE", RecSignals.buildProfile(events, products, 1, 2).stage());
        assertEquals("SPARSE", RecSignals.buildProfile(events, products, 9, 10).stage());
    }

    @Test
    void positiveTypesAreLimitedToSixBehaviorKinds() {
        for (String t : RecSignals.POSITIVE) assertTrue(RecSignals.isPositive(t));
        assertFalse(RecSignals.isPositive("DISLIKE"));
        assertFalse(RecSignals.isPositive("SEARCH"));
        assertFalse(RecSignals.isPositive(null));
    }
}
