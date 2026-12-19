package com.shiguang.mall.recommend;

import com.shiguang.mall.entity.Entities;
import com.shiguang.mall.recommend.RecModels.*;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 行为有效性、时间衰减、画像与热度纯函数（4.2 / 4.3.5 / 4.4）。
 */
public final class RecSignals {
    public static final List<String> POSITIVE = List.of("CLICK", "VIEW", "FAVORITE", "CART", "PURCHASE", "REVIEW");
    private static final Set<String> POSITIVE_SET = Set.copyOf(POSITIVE);

    private RecSignals() {}

    public record EffectiveEvent(long userId, long productId, String type, double weight, LocalDateTime occurredAt,
                                 String requestId, String scene) {}

    public static boolean isPositive(String type) {
        return type != null && POSITIVE_SET.contains(type);
    }

    public static double decay(double baseWeight, LocalDateTime occurredAt, LocalDateTime now, double halfLifeDays) {
        double ageDays = Duration.between(occurredAt, now).toMillis() / 86_400_000.0;
        if (ageDays < 0) ageDays = 0;
        return baseWeight * Math.pow(2.0, -ageDays / halfLifeDays);
    }

    /**
     * 对行为流水应用 4.2 规则：窗口内、仅六类正向行为、CLICK/VIEW 同一用户同一商品同一自然日去重、
     * PURCHASE 同一批次（5 秒内）多次写入视为一次有效购买信号，再计算时效权重。
     */
    public static List<EffectiveEvent> effectiveEvents(List<Entities.UserBehavior> rows, LocalDateTime windowStart,
                                                       LocalDateTime now, Map<String, Double> baseWeights, double halfLifeDays) {
        List<Entities.UserBehavior> sorted = new ArrayList<>();
        for (Entities.UserBehavior b : rows) {
            if (b == null || b.getProductId() == null || !isPositive(b.getBehaviorType())) continue;
            if (b.getOccurredAt() == null) continue;
            if (b.getOccurredAt().isBefore(windowStart) || b.getOccurredAt().isAfter(now)) continue;
            sorted.add(b);
        }
        sorted.sort(Comparator.comparing(Entities.UserBehavior::getOccurredAt).thenComparing(Entities.UserBehavior::getId, Comparator.nullsLast(Long::compareTo)));
        Set<String> seen = new HashSet<>();
        List<EffectiveEvent> result = new ArrayList<>();
        for (Entities.UserBehavior b : sorted) {
            String type = b.getBehaviorType();
            boolean keep = true;
            if ("CLICK".equals(type) || "VIEW".equals(type)) {
                LocalDate day = b.getOccurredAt().toLocalDate();
                keep = seen.add(type + ":" + b.getUserId() + ":" + b.getProductId() + ":" + day);
            } else if ("PURCHASE".equals(type)) {
                long bucket = b.getOccurredAt().toEpochSecond(java.time.ZoneOffset.ofHours(8)) / 5;
                keep = seen.add("PURCHASE:" + b.getUserId() + ":" + b.getProductId() + ":" + bucket);
            }
            if (!keep) continue;
            double base = baseWeights.getOrDefault(type, 1.0);
            result.add(new EffectiveEvent(b.getUserId(), b.getProductId(), type,
                    decay(base, b.getOccurredAt(), now, halfLifeDays), b.getOccurredAt(), b.getRequestId(), b.getScene()));
        }
        return result;
    }

    public static Map<Long, Double> productWeights(List<EffectiveEvent> events) {
        Map<Long, Double> weights = new LinkedHashMap<>();
        for (EffectiveEvent e : events) weights.merge(e.productId(), e.weight(), Double::sum);
        return weights;
    }

    public static Map<Long, List<EffectiveEvent>> groupByUser(List<EffectiveEvent> events) {
        Map<Long, List<EffectiveEvent>> map = new LinkedHashMap<>();
        for (EffectiveEvent e : events) map.computeIfAbsent(e.userId(), k -> new ArrayList<>()).add(e);
        return map;
    }

    public static Map<Long, Map<Long, Double>> userItemWeights(List<EffectiveEvent> events) {
        Map<Long, Map<Long, Double>> map = new LinkedHashMap<>();
        for (EffectiveEvent e : events) {
            map.computeIfAbsent(e.userId(), k -> new LinkedHashMap<>()).merge(e.productId(), e.weight(), Double::sum);
        }
        return map;
    }

    public static List<UserItemWeight> toUserItemWeights(List<EffectiveEvent> events) {
        List<UserItemWeight> list = new ArrayList<>();
        for (Map.Entry<Long, Map<Long, Double>> u : userItemWeights(events).entrySet()) {
            for (Map.Entry<Long, Double> p : u.getValue().entrySet()) list.add(new UserItemWeight(u.getKey(), p.getKey(), p.getValue()));
        }
        return list;
    }

    public record ProfileResult(Map<Long, Double> categoryWeights, Map<String, Double> tagWeights,
                                Double priceLow, Double priceHigh, int viewCount, int favoriteCount,
                                int cartCount, int purchaseCount, int effectiveCount, String stage,
                                LocalDateTime lastActiveAt) {}

    public static ProfileResult buildProfile(List<EffectiveEvent> userEvents, Map<Long, ProductFeature> products,
                                             int sparseMax, int matureMin) {
        Map<Long, Double> cat = new HashMap<>();
        Map<String, Double> tags = new HashMap<>();
        List<double[]> weightedPrices = new ArrayList<>();
        int view = 0, fav = 0, cart = 0, purchase = 0;
        LocalDateTime last = null;
        double totalW = 0;
        for (EffectiveEvent e : userEvents) {
            totalW += e.weight();
            ProductFeature p = products.get(e.productId());
            if (p != null) {
                cat.merge(p.categoryId(), e.weight(), Double::sum);
                if (p.tags() != null) {
                    for (String t : p.tags()) tags.merge(t, e.weight(), Double::sum);
                }
                if (p.price() > 0) weightedPrices.add(new double[]{p.price(), e.weight()});
            }
            switch (e.type()) {
                case "VIEW" -> view++;
                case "FAVORITE" -> fav++;
                case "CART" -> cart++;
                case "PURCHASE" -> purchase++;
                default -> {}
            }
            if (last == null || e.occurredAt().isAfter(last)) last = e.occurredAt();
        }
        double catSum = cat.values().stream().mapToDouble(Double::doubleValue).sum();
        if (catSum > 0) cat.replaceAll((k, v) -> v / catSum);
        List<Map.Entry<String, Double>> tagList = new ArrayList<>(tags.entrySet());
        tagList.sort((a, b) -> {
            int c = Double.compare(b.getValue(), a.getValue());
            return c != 0 ? c : a.getKey().compareTo(b.getKey());
        });
        Map<String, Double> topTags = new LinkedHashMap<>();
        double tagSum = 0;
        for (int i = 0; i < Math.min(50, tagList.size()); i++) {
            topTags.put(tagList.get(i).getKey(), tagList.get(i).getValue());
            tagSum += tagList.get(i).getValue();
        }
        if (tagSum > 0) {
            for (Map.Entry<String, Double> e : topTags.entrySet()) e.setValue(e.getValue() / tagSum);
        }
        Double low = null, high = null;
        if (!weightedPrices.isEmpty()) {
            weightedPrices.sort(Comparator.comparingDouble(a -> a[0]));
            double priceTotal = weightedPrices.stream().mapToDouble(a -> a[1]).sum();
            low = weightedQuantile(weightedPrices, priceTotal, 0.25);
            high = weightedQuantile(weightedPrices, priceTotal, 0.75);
        }
        int count = userEvents.size();
        String stage = count <= 0 ? "COLD" : (count <= sparseMax ? "SPARSE" : (count >= matureMin ? "MATURE" : "SPARSE"));
        return new ProfileResult(cat, topTags, low, high, view, fav, cart, purchase, count, stage, last);
    }

    private static double weightedQuantile(List<double[]> sorted, double totalWeight, double q) {
        if (sorted.isEmpty() || totalWeight <= 0) return 0;
        double target = q * totalWeight;
        double cum = 0;
        for (double[] item : sorted) {
            cum += item[1];
            if (cum >= target) return Math.round(item[0] * 100.0) / 100.0;
        }
        return Math.round(sorted.get(sorted.size() - 1)[0] * 100.0) / 100.0;
    }
}
