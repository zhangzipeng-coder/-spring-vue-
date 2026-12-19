package com.shiguang.mall.recommend;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class RecModels {
    private RecModels() {}

    public record ChannelWeights(double itemcf, double content, double preference, double hot) {
        public double get(String channel) {
            return switch (channel) {
                case "itemcf" -> itemcf;
                case "content" -> content;
                case "preference" -> preference;
                case "hot" -> hot;
                default -> 0;
            };
        }
    }

    public record StageWeights(@JsonProperty("COLD") ChannelWeights COLD,
                               @JsonProperty("SPARSE") ChannelWeights SPARSE,
                               @JsonProperty("MATURE") ChannelWeights MATURE) {
        public ChannelWeights forStage(String stage) {
            return switch (stage) {
                case "COLD" -> COLD;
                case "SPARSE" -> SPARSE;
                default -> MATURE;
            };
        }
    }

    public record Suppress(int purchasedDays, int dislikedDays) {}
    public record Diversity(double maxPerCategoryRatio, int maxConsecutiveSameCategory) {}
    public record Exploration(double ratio, int newProductDays, int minPageSize) {}
    public record Similarity(int topK, int minCooccur, double shrinkage, double itemcfWeight, double contentWeight) {}

    public record Params(double halfLifeDays, int sparseMax, int matureMin, Suppress suppress, Diversity diversity,
                         Exploration exploration, Similarity similarity) {}

    public record RecConfigPayload(StageWeights stageWeights, Map<String, Double> behaviorWeights, Params params) {
        public static RecConfigPayload defaults() {
            StageWeights sw = new StageWeights(
                    new ChannelWeights(0.00, 0.00, 0.55, 0.45),
                    new ChannelWeights(0.25, 0.20, 0.30, 0.25),
                    new ChannelWeights(0.40, 0.25, 0.20, 0.15));
            Map<String, Double> bw = new java.util.LinkedHashMap<>();
            bw.put("CLICK", 1.0);
            bw.put("VIEW", 1.5);
            bw.put("FAVORITE", 3.0);
            bw.put("CART", 4.0);
            bw.put("PURCHASE", 6.0);
            bw.put("REVIEW", 4.0);
            Params p = new Params(30, 9, 10, new Suppress(30, 30), new Diversity(0.4, 2),
                    new Exploration(0.1, 14, 8), new Similarity(50, 2, 1.0, 0.6, 0.4));
            return new RecConfigPayload(sw, bw, p);
        }
    }

    public record SimScores(double cf, double content) {}
    public record UserItemWeight(long userId, long productId, double weight) {}

    public record ProductFeature(long id, long categoryId, long parentCategoryId, String categoryName, String brand,
                                 List<String> tags, double price, String name, String subtitle, LocalDateTime createdAt,
                                 int salesCount, int stock, String mainImage, BigDecimal originalPrice,
                                 BigDecimal ratingAvg, int reviewCount) {}

    public record ExplicitPref(Set<Long> categoryIds, Double minPrice, Double maxPrice, Set<String> tags) {}

    public record UserProfileData(Map<Long, Double> categoryWeights, Map<String, Double> tagWeights,
                                  Double priceLow, Double priceHigh, int effectiveCount, String stage) {}

    public record HardFilter(Long categoryId, Double minPrice, Double maxPrice, Set<String> tags) {
        public static HardFilter none() { return new HardFilter(null, null, null, null); }
    }

    public record RecContext(String scene, int size, RecConfigPayload config, List<ProductFeature> sellable,
                             Map<Long, Map<Long, SimScores>> similarities, Map<Long, Double> hotScores,
                             Map<Long, Double> seedProductWeights, Long contextProductId,
                             Map<Long, Integer> cartProductQuantities, Map<Long, Integer> cartSeedQuantities,
                             Set<Long> purchasedProductIds,
                             Set<Long> dislikedProductIds, boolean excludePurchased, HardFilter hardFilter,
                             boolean diversify, boolean explore, LocalDateTime now, UserProfileData profile,
                             ExplicitPref explicitPref, int effectiveBehaviorCount) {}

    public record RecCandidate(ProductFeature product, double finalScore, List<String> recallSources,
                               Map<String, Double> contributions, String reasonCode, String reasonText,
                               boolean explored, double hotScore) {}
}
